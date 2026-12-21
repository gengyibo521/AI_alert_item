package com.gengyibo.config;

import com.gengyibo.common.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置类
 * 注册拦截器，配置拦截路径
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/user/login")
                .excludePathPatterns("/api/user/logout")
                .excludePathPatterns("/api/user/admin/login")
                // 设备接入接口（无需认证）
                .excludePathPatterns("/api/device/audio/upload")
                .excludePathPatterns("/api/device/video/upload")
                .excludePathPatterns("/api/device/video/recognize")
                // 人脸识别接口（硬件设备功能，无需认证）
                .excludePathPatterns("/api/face/register")
                .excludePathPatterns("/api/face/recognize/**")
                // 静态页面
                .excludePathPatterns("/*.html");
    }
    
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置上传文件访问路径
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:./uploads/");
    }
    
    /**
     * 配置跨域资源共享(CORS)
     * 注意：已改用 CorsFilter 方式处理，此处配置已禁用
     * 请参考 com.gengyibo.config.CorsFilter
     */
    // @Override
    // public void addCorsMappings(CorsRegistry registry) {
    //     registry.addMapping("/api/**")
    //             .allowedOrigins(
    //                 "http://localhost:5173",
    //                 "http://localhost:5174",
    //                 "http://127.0.0.1:5173",
    //                 "http://127.0.0.1:5174",
    //                 "http://localhost:3000",
    //                 "http://localhost:8080"
    //             )
    //             .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
    //             .allowedHeaders("*")
    //             .exposedHeaders("Authorization", "Content-Disposition")
    //             .allowCredentials(true)
    //             .maxAge(3600);
    // }
}
