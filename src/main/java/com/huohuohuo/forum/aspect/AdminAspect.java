package com.huohuohuo.forum.aspect;

import com.huohuohuo.forum.annotation.AdminOnly;
import com.huohuohuo.forum.enums.UserRole;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.entity.User;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

@Aspect
@Component
@RequiredArgsConstructor
public class AdminAspect {

    private final UserMapper userMapper;

    @Around("@annotation(adminOnly)")
    public Object checkAdmin(ProceedingJoinPoint joinPoint, AdminOnly adminOnly) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new RuntimeException("请求上下文获取失败");
        }

        HttpServletRequest request = attributes.getRequest();
        Long userId = (Long) request.getAttribute("userId");

        if (userId == null) {
            throw new RuntimeException("未登录");
        }

        User user = userMapper.findById(userId);
        if (user == null || user.getRole() == null || !user.getRole().equals(UserRole.ADMIN.getCode())) {
            throw new RuntimeException("权限不足");
        }

        return joinPoint.proceed();
    }
}
