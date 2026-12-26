package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.UserAddress;

import java.util.List;

/**
 * 用户地址服务接口
 */
public interface IUserAddressService extends IService<UserAddress> {

    List<UserAddress> getList(Long userId);

    UserAddress getDefault(Long userId);

    void addAddress(UserAddress address, Long userId);

    void updateAddress(UserAddress address, Long userId);

    void deleteAddress(Long id, Long userId);

    void setDefault(Long id, Long userId);

    UserAddress getSellerLocation(Long sellerId);
}
