package com.campus.system.controller;

import com.campus.system.service.IChatMessageService;
import com.campus.system.service.ISystemFeedbackService;
import com.campus.system.service.auth.SessionService.Login;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/file")
public class AttachmentController {
    private final IChatMessageService messages;
    private final ISystemFeedbackService feedback;
    private final ObjectMapper json;

    // 客服只可读取与系统助手（0）的对话。其余私信只对收发双方开放。
    @GetMapping("/message/{id}")
    public ResponseEntity<?> message(@PathVariable Long id, @RequestAttribute Login login) throws IOException {
        var message = messages.getById(id);
        if (message == null || message.getExtData() == null
                || (message.getMsgType() != 4 && message.getMsgType() != 5)) {
            return ResponseEntity.notFound().build();
        }
        boolean support = login.type() == 2 && message.getToUserId() == 0L;
        if (!support && login.userId() != message.getFromUserId() && login.userId() != message.getToUserId()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        String ref = json.readTree(message.getExtData()).path("url").asText();
        return send("message", message.getFromUserId(), ref, message.getMsgType() == 4);
    }

    // 审核员按记录和图片序号访问材料，文件路径由反馈记录确定。
    @GetMapping("/feedback/{id}/{index}")
    public ResponseEntity<?> evidence(@PathVariable Long id, @PathVariable int index) throws IOException {
        var record = feedback.getById(id);
        if (record == null || record.getImages() == null) return ResponseEntity.notFound().build();
        String[] paths = record.getImages().split(",");
        if (index < 0 || index >= paths.length) return ResponseEntity.notFound().build();
        return send("feedback", record.getUserId(), paths[index], true);
    }

    private ResponseEntity<?> send(String module, Long owner, String ref, boolean image) throws IOException {
        String prefix = "/upload/" + module + "/";
        if (!ref.matches(prefix + owner + "-[a-f0-9]{32}\\.[a-z0-9]+")) return ResponseEntity.notFound().build();
        Path root = Path.of("upload", module).toAbsolutePath();
        String name = ref.substring(prefix.length());
        Path path = root.resolve(name);
        if (!Files.isRegularFile(path) || !path.toRealPath().startsWith(root.toRealPath())) {
            return ResponseEntity.notFound().build();
        }
        var result = ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff");
        MediaType mime = MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM);
        if (image && mime.getType().equals("image")) {
            result.contentType(mime);
        } else {
            result.contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString());
        }
        return result.body(new FileSystemResource(path));
    }
}
