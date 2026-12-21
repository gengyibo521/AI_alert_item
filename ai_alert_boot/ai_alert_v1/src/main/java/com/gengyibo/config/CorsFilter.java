package com.gengyibo.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * CORS 跨域过滤器
 * 使用 Filter 方式处理 CORS，比 WebMvcConfigurer 更可靠
 * 设置最高优先级，确保在所有拦截器之前执行
 */
@Component
@Slf4j
@Order(Integer.MIN_VALUE)
public class CorsFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        
        // 获取请求来源
        String origin = httpRequest.getHeader("Origin");
        
        // 允许的域名列表
        String[] allowedOrigins = {
            "http://localhost:5173",
            "http://localhost:5174",
            "http://127.0.0.1:5173",
            "http://127.0.0.1:5174",
            "http://localhost:3000",
            "http://localhost:8080"
        };
        
        // 检查请求来源是否在允许列表中
        if (origin != null) {
            boolean allowed = false;
            for (String allowedOrigin : allowedOrigins) {
                if (allowedOrigin.equals(origin)) {
                    allowed = true;
                    break;
                }
            }
            
            if (allowed) {
                // 设置 CORS 响应头
                httpResponse.setHeader("Access-Control-Allow-Origin", origin);
                httpResponse.setHeader("Access-Control-Allow-Credentials", "true");
                httpResponse.setHeader("Access-Control-Allow-Methods", 
                    "GET, POST, PUT, DELETE, OPTIONS, PATCH");
                httpResponse.setHeader("Access-Control-Allow-Headers", 
                    "Authorization, Content-Type, Accept, X-Requested-With, Origin");
                httpResponse.setHeader("Access-Control-Expose-Headers", 
                    "Authorization, Content-Disposition");
                httpResponse.setHeader("Access-Control-Max-Age", "3600");
                
                log.debug("CORS 允许请求 - Origin: {}, Method: {}, Path: {}", 
                    origin, httpRequest.getMethod(), httpRequest.getRequestURI());
            }
        }
        
        // 处理 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(httpRequest.getMethod())) {
            httpResponse.setStatus(HttpServletResponse.SC_OK);
            return;
        }
        
        // 继续过滤链
        chain.doFilter(request, response);
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        log.info("CORS Filter 初始化完成");
    }

    @Override
    public void destroy() {
        log.info("CORS Filter 销毁");
    }
}
