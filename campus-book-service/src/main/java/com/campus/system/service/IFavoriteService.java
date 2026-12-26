package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.Favorite;

import java.util.List;

public interface IFavoriteService extends IService<Favorite> {

    List<Favorite> getFavoriteList(Long currentUserId);

    void addFavorite(Favorite favorite, Long currentUserId);

    void moveFolder(Favorite req, Long currentUserId);

    void removeFavorites(String ids, Long currentUserId);

    void cancelByBookId(Long bookId, Long currentUserId);

    boolean checkFavorite(Long bookId, Long currentUserId);
}
