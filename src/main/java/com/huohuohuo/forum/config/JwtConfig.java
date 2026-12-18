package com.huohuohuo.forum.config;

import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;

/**
 * JWT 配置。密钥从环境变量 / JVM 参数注入，不再硬编码在源码中。
 * 该类由 Spring 作为配置类加载，静态字段初始化时会立即校验密钥是否存在，
 * 因此配置缺失会在启动阶段就报错，而不是等到第一次请求。
 */
@Configuration
public class JwtConfig {

    /** -Dforum.jwt.secret > 环境变量 JWT_SECRET > .env 注入的 JWT_SECRET 系统属性 */
    public static final String SECRET = resolveSecret();

    // Token 过期时间（7 天）
    public static final long EXPIRATION = 7 * 24 * 60 * 60 * 1000;

    // Token 前缀
    public static final String TOKEN_PREFIX = "Bearer ";

    // Header 名称
    public static final String HEADER_NAME = "Authorization";

    private static String resolveSecret() {
        String value = System.getProperty("forum.jwt.secret");
        if (isBlank(value)) {
            value = System.getenv("JWT_SECRET");
        }
        if (isBlank(value)) {
            // DotenvEnvironmentPostProcessor 在环境准备阶段把 .env 的键值写入系统属性
            value = System.getProperty("JWT_SECRET");
        }
        if (isBlank(value)) {
            throw new IllegalStateException(
                    "缺少 JWT 密钥：请设置环境变量 JWT_SECRET、在项目根目录放 .env，或用 -Dforum.jwt.secret 指定，长度至少 64 字节，见 start.md");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length < 64) {
            throw new IllegalStateException("JWT_SECRET 太短：HS512 签名要求密钥至少 64 字节");
        }
        return value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
