package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.entity.*;
import com.campus.system.mapper.*;
import com.campus.system.service.IFileUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileUploadServiceImpl implements IFileUploadService, FileGCEngine.References {
    @Autowired
    private FileGCEngine fileGCEngine;

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private OrderReviewMapper orderReviewMapper;
    @Autowired
    private SystemFeedbackMapper feedbackMapper;
    @Autowired
    private CommunityMapper communityMapper;
    @Autowired
    private SysBannerMapper bannerMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;

    // 保持数据库中的相对路径与部署目录无关。
    private static final String BASE_UPLOAD_DIR = System.getProperty("user.dir") + File.separator + "upload" + File.separator;
    private static final Path BASE_UPLOAD_PATH = Paths.get(BASE_UPLOAD_DIR).toAbsolutePath().normalize();
    private static final Set<String> ALLOWED_MODULES = Set.of(
            "avatar", "book", "post", "review", "feedback", "message", "ebook", "common", "banner", "comment"
    );
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final Set<String> DOCUMENT_EXTENSIONS = Set.of(".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".txt", ".zip");
    private static final Map<String, Set<String>> MODULE_EXTENSIONS = Map.of(
            "avatar", IMAGE_EXTENSIONS,
            "book", IMAGE_EXTENSIONS,
            "post", IMAGE_EXTENSIONS,
            "review", IMAGE_EXTENSIONS,
            "feedback", IMAGE_EXTENSIONS,
            "comment", IMAGE_EXTENSIONS,
            "banner", IMAGE_EXTENSIONS,
            "ebook", DOCUMENT_EXTENSIONS,
            "message", union(IMAGE_EXTENSIONS, DOCUMENT_EXTENSIONS),
            "common", IMAGE_EXTENSIONS
    );

    @Override
    public String uploadFile(MultipartFile file, String module, Long owner) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        String safeModule = normalizeModule(module);

        String originalFilename = file.getOriginalFilename();
        String suffix = getSafeSuffix(originalFilename, safeModule);

        String newFilename = owner + "-" + UUID.randomUUID().toString().replace("-", "") + suffix;

        try {
            // 按业务模块划分上传目录，例如upload/avatar/
            Path targetDir = BASE_UPLOAD_PATH.resolve(safeModule).normalize();
            if (!targetDir.startsWith(BASE_UPLOAD_PATH)) {
                throw new IllegalArgumentException("上传目录非法");
            }
            Files.createDirectories(targetDir);

            Path dest = targetDir.resolve(newFilename).normalize();
            if (!dest.startsWith(targetDir)) {
                throw new IllegalArgumentException("上传文件路径非法");
            }
            file.transferTo(dest);

            return "/upload/" + safeModule + "/" + newFilename;

        } catch (IOException e) {
            throw new RuntimeException("文件上传失败");
        }
    }

    @Override
    public boolean deleteFile(String fileUrl, Long owner) {
        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("文件路径不能为空");
        }

        String normalizedUrl = normalizeUploadUrl(fileUrl);
        if (normalizedUrl == null || !normalizedUrl.matches("/upload/[a-z]+/" + owner + "-[a-f0-9]{32}\\.[a-z0-9]+")) {
            throw new IllegalArgumentException("只能删除自己上传的文件");
        }
        if (isUrlReferenced(normalizedUrl)) {
            throw new IllegalArgumentException("文件仍被业务数据引用，拒绝删除");
        }

        // 由文件回收服务清理资源
        return fileGCEngine.deletePhysicalFile(normalizedUrl);
    }

    private String normalizeModule(String module) {
        String safeModule = module == null || module.trim().isEmpty() ? "common" : module.trim().toLowerCase();
        if (!ALLOWED_MODULES.contains(safeModule)) {
            throw new IllegalArgumentException("上传模块非法");
        }
        return safeModule;
    }

    private String getSafeSuffix(String originalFilename, String module) {
        if (originalFilename == null || originalFilename.trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        String normalizedName = Paths.get(originalFilename).getFileName().toString();
        int dotIndex = normalizedName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == normalizedName.length() - 1) {
            throw new IllegalArgumentException("文件必须包含合法扩展名");
        }

        String suffix = normalizedName.substring(dotIndex).toLowerCase();
        Set<String> allowedExtensions = MODULE_EXTENSIONS.getOrDefault(module, Set.of());
        if (!allowedExtensions.contains(suffix)) {
            throw new IllegalArgumentException("该模块不允许上传此类型文件");
        }
        return suffix;
    }

    private static Set<String> union(Set<String> left, Set<String> right) {
        java.util.Set<String> result = new java.util.HashSet<>(left);
        result.addAll(right);
        return java.util.Set.copyOf(result);
    }

    private String normalizeUploadUrl(String fileUrl) {
        String rawPath = fileUrl.trim().replace('\\', '/');
        try {
            if (rawPath.startsWith("http://") || rawPath.startsWith("https://")) {
                rawPath = URI.create(rawPath).getPath();
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }

        int uploadIndex = rawPath.indexOf("/upload/");
        if (uploadIndex < 0) {
            return null;
        }
        return rawPath.substring(uploadIndex);
    }

    @Override
    public boolean isUrlReferenced(String fileUrl) {
        return userMapper.selectCount(new QueryWrapper<User>().eq("avatar", fileUrl)) > 0
                || bookMapper.selectCount(new QueryWrapper<Book>()
                .and(w -> w.eq("cover_image", fileUrl).or().eq("file_url", fileUrl).or().like("detail_images", fileUrl))) > 0
                || postMapper.selectCount(new QueryWrapper<Post>().like("images", fileUrl)) > 0
                || commentMapper.selectCount(new QueryWrapper<Comment>().like("images", fileUrl)) > 0
                || orderReviewMapper.selectCount(new QueryWrapper<OrderReview>().like("images", fileUrl)) > 0
                || feedbackMapper.selectCount(new QueryWrapper<SystemFeedback>()
                .like("images", fileUrl)) > 0
                || communityMapper.selectCount(new QueryWrapper<Community>().eq("cover_image", fileUrl)) > 0
                || bannerMapper.selectCount(new QueryWrapper<SysBanner>().eq("custom_image", fileUrl)) > 0
                || chatMessageMapper.selectCount(new QueryWrapper<ChatMessage>()
                .and(w -> w.eq("content", fileUrl).or().like("content", fileUrl).or().like("ext_data", fileUrl))) > 0;
    }
}
