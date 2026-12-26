package com.campus.common.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FileGCEngine {
    public interface References {
        boolean isUrlReferenced(String path);
    }
    private final ObjectProvider<References> references;
    private final Path root = Path.of("upload").toAbsolutePath().normalize();

    // 旧图可能仍被历史评价、其他图书或聊天记录使用。提交后再判断，回滚时保留文件。
    public boolean deletePhysicalFile(String fileUrl) {
        if (fileUrl == null || !fileUrl.matches("/upload/[a-z]+/[0-9]+-[a-f0-9]{32}\\.[a-z0-9]+")) return false;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { removeUnused(fileUrl); }
            });
            return true;
        }
        return removeUnused(fileUrl);
    }

    private boolean removeUnused(String url) {
        Path file = root.resolve(url.substring("/upload/".length())).normalize();
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || !file.toRealPath().startsWith(root.toRealPath())) return false;
            if (references.getObject().isUrlReferenced(url)) return false;
            return Files.deleteIfExists(file);
        } catch (IOException | RuntimeException e) {
            // 清理失败应保留旧文件，不影响已提交的交易或资料更新。
            return false;
        }
    }

    public void compareAndDestroy(String oldImages, String newImages) {
        if (oldImages == null || oldImages.isBlank()) return;
        List<String> kept = newImages == null ? List.of() : Arrays.asList(newImages.split(","));
        for (String old : oldImages.split(",")) {
            if (!kept.contains(old.trim())) deletePhysicalFile(old.trim());
        }
    }
}
