package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.UserAddress;
import com.campus.system.service.IUserAddressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/system/address")
public class UserAddressController {
    @Autowired
    private IUserAddressService addressService;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @GetMapping("/list")
    public Result getList(HttpServletRequest request) {
        return Result.success(addressService.getList(getUserId(request)));
    }

    @GetMapping("/default")
    public Result getDefault(HttpServletRequest request) {
        UserAddress defaultAddress = addressService.getDefault(getUserId(request));
        return Result.success(defaultAddress); // 如果为空，前端判断提示“暂未设置”
    }

    @PostMapping("/add")
    public Result addAddress(@RequestBody UserAddress address, HttpServletRequest request) {
        addressService.addAddress(address, getUserId(request));
        return Result.success("添加成功");
    }

    @PutMapping("/update")
    public Result updateAddress(@RequestBody UserAddress address, HttpServletRequest request) {
        try {
            addressService.updateAddress(address, getUserId(request));
            return Result.success("修改成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result deleteAddress(@PathVariable("id") Long id, HttpServletRequest request){
        try {
            addressService.deleteAddress(id, getUserId(request));
            return Result.success("删除成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/setDefault/{id}")
    public Result setDefault(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            addressService.setDefault(id, getUserId(request));
            return Result.success("设置成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/sellerLocation/{sellerId}")
    public Result getSellerLocation(@PathVariable("sellerId") Long sellerId) {
        UserAddress location = addressService.getSellerLocation(sellerId);
        return Result.success(location);
    }
}
