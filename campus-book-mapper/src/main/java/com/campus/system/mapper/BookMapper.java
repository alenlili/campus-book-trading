package com.campus.system.mapper;

import com.campus.system.entity.Book;
import com.campus.system.dto.BookSearch;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface BookMapper extends BaseMapper<Book> {

    @Select("SELECT * FROM book WHERE id=#{id} FOR UPDATE")
    Book lockById(Long id);

    @Select("SELECT EXISTS(SELECT 1 FROM `order` WHERE book_id=#{id} AND order_status IN (0,1))")
    boolean hasOpenOrder(Long id);

    List<Long> rankBooks(@Param("q") BookSearch query, @Param("viewer") Long viewer,
                         @Param("weights") Map<Integer, Integer> weights);

    long countBooks(@Param("q") BookSearch query, @Param("viewer") Long viewer);

    List<Book> readCards(@Param("ids") List<Long> ids, @Param("viewer") Long viewer);

    List<Integer> favoriteCategories(@Param("viewer") Long viewer);

    List<Integer> paidCategories(@Param("viewer") Long viewer);

    boolean hasBlocks(@Param("viewer") Long viewer);

    List<Map<String, String>> listCampuses(@Param("viewer") Long viewer);
}
