package com.huohuohuo.forum.config;

import com.huohuohuo.forum.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    /** 允许跨域访问的来源（逗号分隔）。同域部署无需配置；手机 APP/PWA 跨域访问时填实际地址 */
    @Value("${forum.cors.allowed-origins:}")
    private String allowedOriginsConfig;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = Arrays.stream(allowedOriginsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
        registry.addMapping("/**")
                // 默认不放行任何跨域来源；需要时在 application.yml 的 forum.cors.allowed-origins 中配置
                .allowedOriginPatterns(origins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                // JWT 走 Authorization 头，不依赖 Cookie，关闭 credentials 可降低 CSRF 类风险
                .allowCredentials(false)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns(
                        "/forum/**",
                        "/upload/**",
                        "/user/**",
                        "/interaction/**",
                        "/comment/**",
                        "/notification/**",
                        "/message/**",
                        "/group/**",
                        "/admin/**")
                .excludePathPatterns("/auth/**", "/forum/categories", "/forum/category/*/posts");
    }

    /** 演示头像等：classpath:/static/images/ → /api/images/（与 context-path 叠加后为完整 URL） */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/images/");
                
        // 映射本地 uploads 文件夹
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + System.getProperty("user.dir") + "/uploads/");
    }
}
