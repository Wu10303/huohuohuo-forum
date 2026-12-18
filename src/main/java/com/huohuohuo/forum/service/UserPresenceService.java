package com.huohuohuo.forum.service;

import com.huohuohuo.forum.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 记录用户最近活跃时间，带节流避免每个请求都打库。
 * 登录成功会单独立即写入（见 {@link com.huohuohuo.forum.service.AuthService}）。
 */
@Service
@RequiredArgsConstructor
public class UserPresenceService {

    private final UserMapper userMapper;

    /** userId -> 上次写入 DB 的时间戳 */
    private final ConcurrentHashMap<Long, Long> lastPersistMs = new ConcurrentHashMap<>();

    private static final long THROTTLE_MS = 5 * 60 * 1000L;

    public void recordActiveThrottled(Long userId) {
        if (userId == null) {
            return;
        }
        long now = System.currentTimeMillis();
        lastPersistMs.compute(userId, (id, prev) -> {
            if (prev != null && now - prev < THROTTLE_MS) {
                return prev;
            }
            userMapper.touchLastActive(id);
            return now;
        });
    }
}
