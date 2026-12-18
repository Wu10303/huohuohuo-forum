package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.ChatGroupMessage;
import com.huohuohuo.forum.entity.DmMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.Nullable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RealtimePushService {

    @Nullable
    private final SimpMessagingTemplate messagingTemplate;

    public void pushDm(Long receiverId, DmMessage message) {
        if (messagingTemplate == null) return;
        messagingTemplate.convertAndSend("/topic/user/" + receiverId + "/dm", message);
        pushUnreadHint(receiverId, "dm");
    }

    public void pushGroup(Long groupId, List<Long> memberIds, ChatGroupMessage message) {
        if (messagingTemplate == null) return;
        messagingTemplate.convertAndSend("/topic/group/" + groupId, message);
        if (memberIds != null) {
            for (Long userId : memberIds) {
                if (userId != null && !userId.equals(message.getSenderId())) {
                    pushUnreadHint(userId, "group");
                }
            }
        }
    }

    public void pushNotification(Long userId, String title) {
        if (messagingTemplate == null) return;
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("time", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/user/" + userId + "/notification", payload);
        pushUnreadHint(userId, "notification");
    }

    private void pushUnreadHint(Long userId, String source) {
        if (messagingTemplate == null) return;
        Map<String, Object> payload = new HashMap<>();
        payload.put("source", source);
        payload.put("time", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/user/" + userId + "/unread", payload);
    }
}
