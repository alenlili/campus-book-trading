package com.campus.system.config;

import com.campus.system.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.nio.file.Path;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final JwtInterceptor jwtInterceptor;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 私信、反馈材料和电子书由各自的业务接口鉴权，不能直接映射整个上传目录。
        for (String module : new String[]{"avatar", "book", "post", "review", "comment", "banner", "common"}) {
            String path = Path.of("upload",module).toAbsolutePath().toUri().toString();
            registry.addResourceHandler("/upload/" + module + "/**")
                    .addResourceLocations(path.endsWith("/") ? path : path + "/");
        }
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor).addPathPatterns("/system/**");
    }
}
