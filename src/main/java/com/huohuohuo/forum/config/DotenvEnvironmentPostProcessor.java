package com.huohuohuo.forum.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 本地开发：把项目根目录 .env 的键值注入 Spring Environment 与 System properties。
 *
 * <p>作用：在 IntelliJ IDEA 里直接运行 ForumApplication.main() 也能拿到 DB_PASSWORD 和
 * JWT_SECRET，不必手工配置 Run Configuration；命令行、打包运行同样适用。</p>
 *
 * <p>优先级：显式环境变量 / -D JVM 参数 &gt; .env。.env 已被 .gitignore 忽略，
 * 生产环境没有该文件时静默跳过，仍走真实环境变量。</p>
 *
 * <p>执行时机为 ApplicationEnvironmentPreparedEvent，早于 JwtConfig 的静态初始化，
 * 所以启动期的密钥校验也能读到。</p>
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String FILE_NAME = ".env";

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path file = Paths.get(System.getProperty("user.dir", "."), FILE_NAME);
        if (!Files.isRegularFile(file)) {
            return;
        }

        Map<String, Object> values = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String text = line.trim();
                if (text.isEmpty() || text.startsWith("#")) {
                    continue;
                }
                int eq = text.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = text.substring(0, eq).trim();
                String value = text.substring(eq + 1).trim();
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                if (key.isEmpty() || value.isEmpty()) {
                    continue;
                }
                values.put(key, value);
                // 仅补缺：不覆盖显式设置的环境变量或 -D 参数
                if (System.getenv(key) == null && System.getProperty(key) == null) {
                    System.setProperty(key, value);
                }
            }
        } catch (IOException e) {
            // .env 读取失败时退回原有环境变量逻辑，不阻断启动
            return;
        }

        if (!values.isEmpty()) {
            environment.getPropertySources().addLast(new MapPropertySource("localDotenv", values));
            System.out.println("[dotenv] loaded " + values.size() + " entries from " + file);
        }
    }
}
