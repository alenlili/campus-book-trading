package com.campus.system.service;

import org.springframework.web.multipart.MultipartFile;

public interface IFileUploadService {
    String uploadFile(MultipartFile file, String module, Long owner);

    boolean deleteFile(String fileUrl, Long owner);
}
