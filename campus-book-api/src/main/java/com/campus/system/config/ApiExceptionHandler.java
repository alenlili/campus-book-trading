package com.campus.system.config;

import com.campus.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<?> invalid(IllegalArgumentException e) {
        return Result.error(400, e.getMessage());
    }

    @ExceptionHandler(SecurityException.class)
    public Result<?> forbidden(SecurityException e) {
        return Result.error(403, e.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public Result<?> duplicate() {
        return Result.error(409, "记录已存在，请检查后重试");
    }

    @ExceptionHandler(RedisConnectionFailureException.class)
    public Result<?> unavailable() {
        return Result.error(503, "会话服务暂时不可用，请稍后重试");
    }

    @ExceptionHandler({NumberFormatException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class, ServletRequestBindingException.class})
    public Result<?> malformed() {
        return Result.error(400, "请检查请求参数");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> tooLarge() {
        return Result.error(413, "文件超过上传大小限制");
    }

    @ExceptionHandler(RuntimeException.class)
    public Result<?> unexpected(RuntimeException error) {
        // 数据库和第三方异常可能携带 SQL、凭据或请求内容，日志只记录异常位置。
        var trace = error.getStackTrace();
        log.error("请求处理失败，{} at {}", error.getClass().getSimpleName(), trace.length > 0 ? trace[0] : "unknown");
        return Result.error(500, "服务暂时不可用，请稍后重试");
    }
}
