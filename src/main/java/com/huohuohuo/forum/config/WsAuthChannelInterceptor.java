package com.huohuohuo.forum.config;

import com.huohuohuo.forum.mapper.GroupMapper;
import com.huohuohuo.forum.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * STOMP 订阅鉴权。
 *
 * 之前 /ws 端点没有任何鉴权，只要知道 userId 就能订阅 /topic/user/{id}/dm 读到他人的私信与通知。
 * 现在要求：
 *   1) CONNECT 帧携带 Authorization: Bearer &lt;token&gt;，校验通过后把 userId 写入会话属性；
 *   2) SUBSCRIBE 时，/topic/user/{id}/* 的 id 必须是本人；
 *      /topic/group/{id} 必须确认订阅者是该群成员；其它主题一律拒绝。
 *
 * 用 ObjectProvider 延迟取 GroupMapper，避免 WebSocket 配置在容器早期强拉 MyBatis / 数据源 Bean。
 */
@Component
@RequiredArgsConstructor
public class WsAuthChannelInterceptor implements ChannelInterceptor {

    private static final String UID_KEY = "wsUserId";
    private static final String USER_TOPIC_PREFIX = "/topic/user/";
    private static final String GROUP_TOPIC_PREFIX = "/topic/group/";

    private final ObjectProvider<GroupMapper> groupMapperProvider;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == null) {
            return message; // 非 STOMP 控制帧
        }

        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs == null) {
            if (command == StompCommand.CONNECT || command == StompCommand.SUBSCRIBE) {
                throw new MessageDeliveryException(message, "WebSocket 会话上下文缺失");
            }
            return message;
        }

        if (command == StompCommand.CONNECT) {
            String auth = accessor.getFirstNativeHeader(JwtConfig.HEADER_NAME);
            if (auth == null || !auth.startsWith(JwtConfig.TOKEN_PREFIX)) {
                throw new MessageDeliveryException(message, "WebSocket 未登录");
            }
            String token = auth.substring(JwtConfig.TOKEN_PREFIX.length());
            if (!JwtUtil.validateToken(token)) {
                throw new MessageDeliveryException(message, "WebSocket token 无效或已过期");
            }
            attrs.put(UID_KEY, JwtUtil.getUserIdFromToken(token));
            return message;
        }

        if (command == StompCommand.SUBSCRIBE) {
            Object uid = attrs.get(UID_KEY);
            if (!(uid instanceof Long)) {
                throw new MessageDeliveryException(message, "WebSocket 未登录");
            }
            String destination = accessor.getDestination();
            if (destination == null || !isAllowedDestination(destination, (Long) uid)) {
                throw new MessageDeliveryException(message, "无权订阅该主题");
            }
        }

        return message;
    }

    private boolean isAllowedDestination(String destination, Long userId) {
        if (destination.startsWith(USER_TOPIC_PREFIX)) {
            String rest = destination.substring(USER_TOPIC_PREFIX.length());
            int slash = rest.indexOf('/');
            if (slash <= 0) {
                return false;
            }
            String idPart = rest.substring(0, slash);
            String channel = rest.substring(slash + 1);
            if (!("unread".equals(channel) || "notification".equals(channel) || "dm".equals(channel))) {
                return false;
            }
            try {
                return Long.parseLong(idPart) == userId;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        if (destination.startsWith(GROUP_TOPIC_PREFIX)) {
            String idPart = destination.substring(GROUP_TOPIC_PREFIX.length());
            if (idPart.isEmpty() || idPart.contains("/")) {
                return false;
            }
            GroupMapper mapper = groupMapperProvider.getIfAvailable();
            if (mapper == null) {
                return false; // 拿不到数据访问层时，安全优先：拒绝
            }
            try {
                return mapper.findMember(Long.parseLong(idPart), userId) != null;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        return false;
    }
}
