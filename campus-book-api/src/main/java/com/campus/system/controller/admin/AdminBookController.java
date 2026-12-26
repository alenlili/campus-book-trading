package com.campus.system.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;
import com.campus.system.service.admin.IAdminBookService;
import com.campus.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/admin/book")
public class AdminBookController {
    @Autowired
    private IAdminBookService adminBookService;

    @GetMapping("/list")
    public Result getBookList(
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "isElectronic", required = false) Integer isElectronic,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize){

        Page<Book> page = adminBookService.getBookList(title, isElectronic, status, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/update")
    public Result updateBook(@RequestBody Book book) {
        try {
            adminBookService.updateBook(book);
            return Result.success("商品已更新");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/lock/{id}")
    public Result lockBook(@PathVariable("id") Long id, @RequestBody Map<String, String> params) {
        try {
            adminBookService.lockBook(id, params.get("reason"));
            return Result.success("已下架并通知卖家");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @PutMapping("/unlock/{id}")
    public Result unlockBook(@PathVariable("id") Long id) {
        try {
            adminBookService.unlockBook(id);
            return Result.success("已解封并通知卖家");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @DeleteMapping("/delete/{id}")
    public Result permanentDeleteBook(@PathVariable("id") Long id) {
        try {
            adminBookService.permanentDeleteBook(id);
            return Result.success("永久删除成功");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }
}
