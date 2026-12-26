package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.Order;
import com.campus.system.service.IBookService;
import com.campus.system.service.IOrderService;
import com.campus.system.service.auth.SessionService.Login;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/file")
public class EbookController {
    private final IBookService books;
    private final IOrderService orders;

    @GetMapping("/ebook/{id}")
    public ResponseEntity<?> download(@PathVariable long id, @RequestAttribute Login login) throws IOException {
        var book = books.getById(id);
        if (book == null || !Byte.valueOf((byte) 1).equals(book.getIsElectronic())) return ResponseEntity.notFound().build();
        boolean manager = login.type() == 2 || book.getUserId().equals(login.userId());
        if (!manager && !orders.lambdaQuery().eq(Order::getBuyerId,login.userId()).eq(Order::getBookId,id)
                .eq(Order::getPayStatus,1).ne(Order::getOrderStatus,3).exists()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        String ref = book.getFileUrl();
        if (ref == null || ref.isBlank()) return ResponseEntity.notFound().build();
        if (!ref.startsWith("/upload/ebook/")) {
            // 网盘提取码作为纯文本展示，不在服务器请求卖家提供的链接。
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.success(ref));
        }
        String filename = ref.substring("/upload/ebook/".length());
        if (!filename.matches("[0-9]+-[a-f0-9]{32}\\.[a-z0-9]+")) return ResponseEntity.notFound().build();
        Path root = Path.of("upload","ebook").toAbsolutePath();
        Path path = root.resolve(filename);
        if (!Files.isRegularFile(path) || !path.toRealPath().startsWith(root.toRealPath())) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(filename).build().toString())
                .body(new FileSystemResource(path));
    }
}
