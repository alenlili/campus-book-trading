package com.campus.system.service.impl;

import com.campus.system.dto.BookPage;
import com.campus.system.dto.BookSearch;
import com.campus.system.entity.Book;
import com.campus.system.mapper.BookMapper;
import com.campus.system.service.cache.BookFeedCache;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookDiscoveryTest {
    private final BookMapper mapper = mock(BookMapper.class);
    private final BookFeedCache cache = mock(BookFeedCache.class);
    private final BookServiceImpl service = new BookServiceImpl();

    BookDiscoveryTest() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "feedCache", cache);
    }

    @Test
    void searchTreatsWildcardsLiterallyAndRejectsUnboundedPages() {
        BookSearch q = new BookSearch();
        q.setKeyword("  5%_!  ");
        q.validate();
        assertEquals("5!%!_!!", q.getPattern());
        assertFalse(q.isSharedPage());
        q.setSize(Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> service.search(q, null));
        verifyNoInteractions(mapper, cache);
    }

    @Test
    void campusMustBelongToASchool() {
        BookSearch q = new BookSearch();
        q.setCampus("东区");
        assertThrows(IllegalArgumentException.class, q::validate);
        q.setSchool("示例大学");
        q.validate();
        assertFalse(q.isSharedPage());
    }

    @Test
    void recommendationsWeightPaidOrdersAndKeepPreferencesPrivate() {
        BookSearch q = new BookSearch();
        q.setSort("recommend");
        when(mapper.favoriteCategories(7L)).thenReturn(List.of(1, 2, 2));
        when(mapper.paidCategories(7L)).thenReturn(List.of(1));
        when(mapper.countBooks(q, 7L)).thenReturn(1L);
        when(mapper.rankBooks(q, 7L, Map.of(1, 4, 2, 2))).thenReturn(List.of(9L));
        when(mapper.readCards(List.of(9L), 7L)).thenReturn(List.of(new Book()));
        BookPage result = service.search(q, 7L);
        assertTrue(result.personalized());
        assertEquals(1, result.records().size());
        verifyNoInteractions(cache);
    }

    @Test
    void staleHotBookIsReplacedWhenItGoesOffline() {
        BookSearch q = new BookSearch();
        q.setSort("recommend");
        when(cache.firstPage(eq("hot"), any())).thenReturn(new BookFeedCache.Ranking(List.of(1L), 2));
        when(mapper.readCards(List.of(1L), null)).thenReturn(List.of());
        when(mapper.countBooks(q, null)).thenReturn(1L);
        when(mapper.rankBooks(q, null, Map.of())).thenReturn(List.of(2L));
        Book available = new Book();
        when(mapper.readCards(List.of(2L), null)).thenReturn(List.of(available));
        BookPage result = service.search(q, null);
        assertEquals(List.of(available), result.records());
        assertFalse(result.personalized());
        verify(cache).invalidate();
    }

    @Test
    void blockListChangesTheCountAsWellAsTheVisibleBooks() {
        when(mapper.hasBlocks(7L)).thenReturn(true);
        BookSearch q = new BookSearch();
        service.search(q, 7L);
        verify(mapper).countBooks(q, 7L);
        verifyNoInteractions(cache);
    }

    @Test
    void coverProxyOnlyAcceptsOpenLibraryImages() {
        assertTrue(BookServiceImpl.isAllowedOpenLibraryCover(URI.create("https://covers.openlibrary.org/b/id/12-L.jpg")));
        assertFalse(BookServiceImpl.isAllowedOpenLibraryCover(URI.create("https://covers.openlibrary.org:8081/b/id/12-L.jpg")));
        assertFalse(BookServiceImpl.isAllowedOpenLibraryCover(URI.create("https://covers.openlibrary.org@other.invalid/b/id/12-L.jpg")));
        assertFalse(BookServiceImpl.isAllowedOpenLibraryCover(URI.create("https://covers.openlibrary.org/other")));
    }

    @Test
    void recommendationSqlBindsWeightsAndKeywordWithoutStringInterpolation() throws Exception {
        Configuration configuration = new Configuration();
        String resource = "mapper/BookMapper.xml";
        try (var input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }

        BookSearch q = new BookSearch();
        q.setKeyword("100%大学英语");
        q.setSort("recommend");
        q.setSchool("示例大学");
        q.setCampus("东区");
        q.validate();
        var statement = configuration.getMappedStatement(BookMapper.class.getName() + ".rankBooks");
        String sql = statement.getBoundSql(Map.of("q", q, "viewer", 7L, "weights", Map.of(3, 5))).getSql();
        assertFalse(sql.contains(q.getKeyword()));
        assertTrue(sql.contains("u.campus = ?"));
        assertTrue(sql.contains("CASE b.category_id"));
        assertTrue(sql.contains("o.order_status != 3"));
        assertTrue(sql.contains("LIMIT ? OFFSET ?"));
    }
}
