package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.UserAddress;
import com.campus.system.mapper.UserAddressMapper;
import com.campus.system.service.IUserAddressService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户地址管理
 */
@Service
public class UserAddressServiceImpl extends ServiceImpl<UserAddressMapper, UserAddress> implements IUserAddressService {

    @Override
    public List<UserAddress> getList(Long userId) {
        QueryWrapper<UserAddress> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).orderByDesc("is_default").orderByDesc("create_time");
        return this.list(qw);
    }

    @Override
    public UserAddress getDefault(Long userId) {
        QueryWrapper<UserAddress> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("is_default", 1).last("LIMIT 1");
        return this.getOne(qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAddress(UserAddress address, Long userId) {
        address.setUserId(userId);
        address.setCreateTime(LocalDateTime.now());

        // 首个地址或用户指定的地址设为默认
        long count = this.count(new QueryWrapper<UserAddress>().eq("user_id", userId));
        if (count == 0) {
            address.setIsDefault(1);
        } else if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            // 先清除旧的默认标识
            clearDefaultAddress(userId);
        } else {
            address.setIsDefault(0);
        }

        this.save(address);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAddress(UserAddress address, Long userId) {
        // 仅可编辑自己的地址
        UserAddress oldAddress = this.getById(address.getId());
        if (oldAddress == null || !oldAddress.getUserId().equals(userId)) {
            throw new SecurityException("无权修改该地址");
        }

        if (address.getIsDefault() != null && address.getIsDefault() == 1 && oldAddress.getIsDefault() != 1) {
            clearDefaultAddress(userId);
        }

        address.setUpdateTime(LocalDateTime.now());
        address.setUserId(userId);
        this.updateById(address);
    }

    @Override
    public void deleteAddress(Long id, Long userId) {
        UserAddress address = this.getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new SecurityException("无权操作");
        }
        this.removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long id, Long userId) {
        UserAddress address = this.getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new SecurityException("无权操作");
        }

        // 清除该用户所有地址的默认标识
        clearDefaultAddress(userId);

        // 将选中地址设为默认
        address.setIsDefault(1);
        this.updateById(address);
    }

    @Override
    public UserAddress getSellerLocation(Long sellerId) {
        QueryWrapper<UserAddress> qw = new QueryWrapper<>();
        // 查找该卖家的默认地址
        qw.eq("user_id", sellerId).eq("is_default", 1).last("LIMIT 1");
        UserAddress address = this.getOne(qw);

        if (address == null) {
            return null;
        }

        // 脱敏处理
        UserAddress location = new UserAddress();
        location.setProvince(address.getProvince());
        location.setDistrict(address.getDistrict());

        String rawCity = address.getCity();
        if (rawCity != null && (rawCity.equals("市辖区") || rawCity.equals("县"))) {
            // 直辖市的“市辖区”不能用于同城匹配，改用省级名称。
            location.setCity(address.getProvince());
        } else {
            location.setCity(rawCity);
        }

        return location;
    }

    /**
     * 清除指定用户的全部默认地址标识
     */
    private void clearDefaultAddress(Long userId) {
        UpdateWrapper<UserAddress> uw = new UpdateWrapper<>();
        uw.eq("user_id", userId).set("is_default", 0);
        this.update(uw);
    }
}
