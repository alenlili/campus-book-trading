package com.campus.system.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class BookSearch {
    private static final Set<String> SORTS = Set.of("latest", "hot", "recommend", "priceAsc", "priceDesc");

    private String keyword;
    private Integer categoryId;
    private Byte isElectronic;
    private boolean official;
    private String school;
    private String campus;
    private String city;
    private String sort = "latest";
    private int page = 1;
    private int size = 12;

    public void validate() {
        if (page < 1 || page > 10000 || size < 1 || size > 48) {
            throw new IllegalArgumentException("页码或每页条数超出范围");
        }
        if (sort == null || !SORTS.contains(sort)) {
            throw new IllegalArgumentException("不支持该排序方式");
        }
        keyword = normalize(keyword, 80);
        school = normalize(school, 100);
        campus = normalize(campus, 100);
        city = normalize(city, 50);
        if (campus != null && school == null) {
            throw new IllegalArgumentException("请选择校区所属学校");
        }
    }

    private String normalize(String text, int limit) {
        if (text == null || text.isBlank()) return null;
        if (text.length() > limit) throw new IllegalArgumentException("搜索条件过长");
        return text.strip();
    }

    public int getOffset() {
        return (page - 1) * size;
    }

    // 搜索 % 或 _ 时仍按字面匹配，避免通配符扩大查询范围。
    public String getPattern() {
        return keyword == null ? null : keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    public String getIsbn() {
        return keyword == null ? null : keyword.replace("-", "").replace(" ", "");
    }

    public boolean isSharedPage() {
        return page == 1 && size == 12 && keyword == null && categoryId == null
                && isElectronic == null && !official && school == null && campus == null && city == null
                && ("latest".equals(sort) || "hot".equals(sort));
    }
}
