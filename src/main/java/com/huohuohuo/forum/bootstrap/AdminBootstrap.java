package com.huohuohuo.forum.bootstrap;

import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.enums.UserRole;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String DISABLED_DEFAULT_PASSWORD = "!disabled";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${APP_ADMIN_PASSWORD:}")
    private String initialPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (initialPassword == null || initialPassword.isBlank()) {
            return;
        }
        if (!PasswordPolicy.isStrong(initialPassword)) {
            throw new IllegalStateException("APP_ADMIN_PASSWORD 必须包含大小写字母和数字，长度8-20位");
        }

        User admin = userMapper.findByUsername("admin");
        if (admin == null) {
            Date now = new Date();
            User newAdmin = new User()
                    .setUsername("admin")
                    .setPassword(passwordEncoder.encode(initialPassword))
                    .setNickname("管理员")
                    .setAvatar("/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png")
                    .setRole(UserRole.ADMIN.getCode())
                    .setPoints(0)
                    .setStatus(1)
                    .setSalt("")
                    .setCreateTime(now)
                    .setUpdateTime(now);
            userMapper.insert(newAdmin);
            log.info("已使用 APP_ADMIN_PASSWORD 创建管理员账号");
            return;
        }

        if (DISABLED_DEFAULT_PASSWORD.equals(admin.getPassword())) {
            userMapper.updatePassword(admin.getId(), passwordEncoder.encode(initialPassword), "");
            userMapper.updateStatus(admin.getId(), 1);
            log.info("已使用 APP_ADMIN_PASSWORD 重新启用默认管理员账号");
        }
    }
}
