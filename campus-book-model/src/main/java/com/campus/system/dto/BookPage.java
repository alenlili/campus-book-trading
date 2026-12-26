package com.campus.system.dto;

import com.campus.system.entity.Book;

import java.util.List;

public record BookPage(List<Book> records, long total, boolean personalized) {
}
