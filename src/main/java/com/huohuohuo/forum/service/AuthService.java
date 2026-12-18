package com.huohuohuo.forum.service;

import com.huohuohuo.forum.dto.LoginRequest;
import com.huohuohuo.forum.dto.LoginResponse;
import com.huohuohuo.forum.dto.RegisterRequest;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.enums.UserRole;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.JwtUtil;
import com.huohuohuo.forum.util.PasswordPolicy;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new RuntimeException("用户名或密码错误");
        }

        if (isBcryptHash(user.getPassword())) {
            if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                throw new RuntimeException("用户名或密码错误");
            }
        } else {
            String legacyHash = encryptLegacyPassword(request.getPassword(), user.getSalt());
            if (!legacyHash.equals(user.getPassword())) {
                throw new RuntimeException("用户名或密码错误");
            }
            userMapper.updatePassword(user.getId(), passwordEncoder.encode(request.getPassword()), "");
            user.setPassword(null);
            user.setSalt("");
        }

        String token = JwtUtil.generateToken(user.getId(), user.getUsername());
        userMapper.touchLastActive(user.getId());
        user.setPassword(null);

        return new LoginResponse(token, user);
    }

    public void register(RegisterRequest request) {
        if (!PasswordPolicy.isStrong(request.getPassword())) {
            throw new RuntimeException("密码必须包含大小写字母和数字，长度8-20位");
        }

        User existUser = userMapper.findByUsername(request.getUsername());
        if (existUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        if (StringUtils.isNotBlank(request.getEmail())) {
            User emailUser = userMapper.findByEmail(request.getEmail());
            if (emailUser != null) {
                throw new RuntimeException("邮箱已被注册");
            }
        }

        Date now = new Date();
        User newUser = new User()
                .setUsername(request.getUsername())
                .setPassword(passwordEncoder.encode(request.getPassword()))
                .setNickname(sensitiveWordFilter.mask(request.getNickname()))
                .setEmail(request.getEmail())
                .setPhone(request.getPhone())
                .setRole(UserRole.USER.getCode())
                .setPoints(0)
                .setStatus(1)
                .setSalt("")
                .setAvatar("/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png")
                .setCreateTime(now)
                .setUpdateTime(now);

        userMapper.insert(newUser);
    }

    public User getUserById(Long userId) {
        User user = userMapper.findById(userId);
        if (user != null) {
            user.setPassword(null);
            user.setSalt(null);
        }
        return user;
    }

    public void updateProfile(Long userId, String nickname, String avatar) {
        if (StringUtils.isBlank(nickname) || nickname.trim().length() > 30) {
            throw new RuntimeException("昵称长度必须为1-30位");
        }
        if (StringUtils.isBlank(avatar) || avatar.length() > 500
                || !(avatar.startsWith("/") || avatar.startsWith("https://"))) {
            throw new RuntimeException("头像地址不合法");
        }

        User user = new User()
                .setId(userId)
                .setNickname(sensitiveWordFilter.mask(nickname.trim()))
                .setAvatar(avatar);
        userMapper.updateProfile(user);
    }

    public void updatePassword(Long userId, String oldPassword, String newPassword) {
        if (!PasswordPolicy.isStrong(newPassword)) {
            throw new RuntimeException("新密码必须包含大小写字母和数字，长度8-20位");
        }

        User user = userMapper.findById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (!matchesPassword(user, oldPassword)) {
            throw new RuntimeException("原密码错误");
        }

        userMapper.updatePassword(userId, passwordEncoder.encode(newPassword), "");
    }

    private boolean matchesPassword(User user, String rawPassword) {
        if (isBcryptHash(user.getPassword())) {
            return passwordEncoder.matches(rawPassword, user.getPassword());
        }
        return encryptLegacyPassword(rawPassword, user.getSalt()).equals(user.getPassword());
    }

    private boolean isBcryptHash(String password) {
        return password != null && (password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$"));
    }

    private String encryptLegacyPassword(String password, String salt) {
        return DigestUtils.md5Hex(password + salt);
    }
}
