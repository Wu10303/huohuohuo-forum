package com.huohuohuo.forum.interceptor;

import com.huohuohuo.forum.config.JwtConfig;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.service.UserPresenceService;
import com.huohuohuo.forum.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final UserPresenceService userPresenceService;
    private final UserMapper userMapper;

    /** 允许匿名访问的 GET（浏览帖子、评论等） */
    private static boolean isAnonymousGetAllowed(String method, String servletPath) {
        if (!"GET".equals(method)) {
            return false;
        }
        if (servletPath.matches("^/forum/post/\\d+$")) {
            return true;
        }
        if ("/forum/posts/recent".equals(servletPath)) {
            return true;
        }
        if ("/forum/posts/explore".equals(servletPath)) {
            return true;
        }
        if (servletPath.matches("^/comment/post/\\d+$")) {
            return true;
        }
        if (servletPath.matches("^/interaction/user/\\d+/follow-stats$")) {
            return true;
        }
        if (servletPath.matches("^/user/\\d+/(profile|posts|following|followers|friends)$")) {
            return true;
        }
        if (servletPath.startsWith("/forum/home/")) {
            return true;
        }
        if (servletPath.matches("^/interaction/post/\\d+/state$")) {
            return true;
        }
        return false;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 处理跨域预检请求
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader(JwtConfig.HEADER_NAME);
        boolean anonymousGetAllowed = isAnonymousGetAllowed(request.getMethod(), request.getServletPath());

        // 匿名 GET 场景：如果带了有效 token，也要解析并注入用户信息，避免关系状态计算错误
        if (anonymousGetAllowed) {
            if (authHeader != null && authHeader.startsWith(JwtConfig.TOKEN_PREFIX)) {
                String token = authHeader.substring(JwtConfig.TOKEN_PREFIX.length());
                if (JwtUtil.validateToken(token)) {
                    Long userId = JwtUtil.getUserIdFromToken(token);
                    if (isActiveUser(userId)) {
                        request.setAttribute("userId", userId);
                        request.setAttribute("username", JwtUtil.getUsernameFromToken(token));
                    }
                }
            }
            touchPresenceQuietly(request);
            return true;
        }

        if (authHeader == null || !authHeader.startsWith(JwtConfig.TOKEN_PREFIX)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"未登录或token已过期\"}");
            return false;
        }

        String token = authHeader.substring(JwtConfig.TOKEN_PREFIX.length());

        if (!JwtUtil.validateToken(token)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"token无效或已过期\"}");
            return false;
        }

        Long userId = JwtUtil.getUserIdFromToken(token);
        if (!isActiveUser(userId)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"账户已被禁用或token无效\"}");
            return false;
        }
        request.setAttribute("userId", userId);
        request.setAttribute("username", JwtUtil.getUsernameFromToken(token));

        touchPresenceQuietly(request);
        return true;
    }

    private boolean isActiveUser(Long userId) {
        if (userId == null) {
            return false;
        }
        User user = userMapper.findById(userId);
        return user != null && Integer.valueOf(1).equals(user.getStatus());
    }

    private void touchPresenceQuietly(HttpServletRequest request) {
        Object uid = request.getAttribute("userId");
        if (uid instanceof Long) {
            try {
                userPresenceService.recordActiveThrottled((Long) uid);
            } catch (Exception ignored) {
                // 不因活跃统计失败阻断请求
            }
        }
    }
}
