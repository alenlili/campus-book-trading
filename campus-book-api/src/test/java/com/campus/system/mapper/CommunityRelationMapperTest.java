package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.campus.system.entity.CommunityRelation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CommunityRelationMapperTest {
    private final CommunityRelationMapper mapper = mock(CommunityRelationMapper.class, CALLS_REAL_METHODS);

    private CommunityRelation action(long targetId, int type) {
        var relation = new CommunityRelation();
        relation.setTargetId(targetId);
        relation.setRelationType(type);
        return relation;
    }

    @Test
    void readingAFeedKeepsEveryReactionOnItsOwnPost() {
        doReturn(List.of(action(15, 1), action(15, 3), action(28, 4)))
                .when(mapper).selectList(any(Wrapper.class));
        var actions = mapper.actions(7L, 2, List.of(15L, 28L, 63L));
        assertEquals(Set.of(1, 3), actions.get(15L));
        assertEquals(Set.of(4), actions.get(28L));
        assertFalse(actions.containsKey(63L));
        verify(mapper, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void guestsAndEmptyPagesSkipTheDatabase() {
        assertTrue(mapper.actions(null, 1, List.of(1L)).isEmpty());
        assertTrue(mapper.actions(7L, 2, List.of()).isEmpty());
        verify(mapper, never()).selectList(any(Wrapper.class));
    }
}
