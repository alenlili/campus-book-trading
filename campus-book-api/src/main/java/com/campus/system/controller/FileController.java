package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.IFileUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/system/file")
public class FileController {
    @Autowired
    private IFileUploadService fileUploadService;

    @PostMapping("/upload")
    public Result<String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "module", defaultValue = "common") String module,
            HttpServletRequest request) {
        try {
            String fileUrl = fileUploadService.uploadFile(file, module, (Long) request.getAttribute("currentUserId"));
            return Result.success(fileUrl);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PostMapping("/delete")
    public Result<String> deleteFile(@RequestParam("fileUrl") String fileUrl, HttpServletRequest request) {
        try {
            boolean isDeleted = fileUploadService.deleteFile(fileUrl, (Long) request.getAttribute("currentUserId"));
            if (isDeleted) {
                return Result.success("文件已删除");
            } else {
                // 重复删除已移除的文件按成功处理。
                return Result.success("文件不存在或已删除");
            }
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }
}
