package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.User;

import java.util.Map;

public interface IUserService extends IService<User> {

    void registerUser(User user);

    Map<String, Object> loginUser(User user);

    Map<String, Object> loginAdmin(User user);

    User getUserInfo(Long id);

    void updateProfile(User userReq, Long currentUserId);

    void updatePassword(Map<String, String> params, Long currentUserId);
}
