package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.Notification;
import com.huohuohuo.forum.enums.NotificationType;
import com.huohuohuo.forum.mapper.NotificationMapper;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final RealtimePushService realtimePushService;

    public List<Notification> getUserNotifications(Long userId, int page, int size) {
        return notificationMapper.findByUserId(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }

    public int getUnreadCount(Long userId) {
        return notificationMapper.countUnread(userId);
    }

    public Map<String, Object> getGroupedNotifications(Long userId, int page, int size, String type) {
        List<Notification> all = notificationMapper.findByUserId(userId, 0, 200);
        String t = type == null ? "all" : type.toLowerCase();
        List<Notification> filtered = all.stream()
                .filter(n -> matchType(n.getType(), t))
                .skip(PageUtil.offset(page, size))
                .limit(PageUtil.limit(size))
                .collect(Collectors.toList());

        Map<String, Long> countMap = buildUnreadCountMap(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("list", filtered);
        result.put("unread", countMap);
        result.put("type", t);
        return result;
    }

    public void createNotification(Long userId, NotificationType type, String title, String content, Long relatedId) {
        Notification notification = new Notification()
                .setUserId(userId)
                .setType(type.getCode())
                .setTitle(title)
                .setContent(content)
                .setRelatedId(relatedId);

        notificationMapper.insert(notification);
        realtimePushService.pushNotification(userId, title);
    }

    public boolean markAsRead(Long notificationId, Long userId) {
        // 验证消息是否属于该用户
        List<Notification> notifications = notificationMapper.findByUserId(userId, 0, 1000);
        boolean belongsToUser = notifications.stream()
                .anyMatch(n -> n.getId().equals(notificationId));

        if (belongsToUser) {
            return notificationMapper.markAsRead(notificationId) > 0;
        }
        return false;
    }

    public boolean markAllAsRead(Long userId) {
        return notificationMapper.markAllAsRead(userId) > 0;
    }

    public boolean deleteNotification(Long notificationId, Long userId) {
        // 验证消息是否属于该用户
        List<Notification> notifications = notificationMapper.findByUserId(userId, 0, 1000);
        boolean belongsToUser = notifications.stream()
                .anyMatch(n -> n.getId().equals(notificationId));

        if (belongsToUser) {
            return notificationMapper.deleteById(notificationId) > 0;
        }
        return false;
    }

    private boolean matchType(Integer code, String type) {
        if ("all".equals(type)) return true;
        if ("like".equals(type)) return NotificationType.LIKE.getCode().equals(code);
        if ("favorite".equals(type)) return NotificationType.FAVORITE.getCode().equals(code);
        if ("comment".equals(type)) return NotificationType.COMMENT.getCode().equals(code);
        if ("follow".equals(type)) return NotificationType.FOLLOW.getCode().equals(code);
        if ("system".equals(type)) return NotificationType.SYSTEM.getCode().equals(code);
        return true;
    }

    private Map<String, Long> buildUnreadCountMap(Long userId) {
        Map<String, Long> countMap = new HashMap<>();
        countMap.put("all", 0L);
        countMap.put("like", 0L);
        countMap.put("favorite", 0L);
        countMap.put("comment", 0L);
        countMap.put("follow", 0L);
        countMap.put("system", 0L);
        long total = 0;
        long like = 0;
        long favorite = 0;
        long comment = 0;
        long follow = 0;
        long system = 0;
        for (Map<String, Object> row : notificationMapper.countUnreadByType(userId)) {
            Object typeObj = row.get("type");
            Object cntObj = row.get("cnt");
            if (typeObj == null || cntObj == null) {
                continue;
            }
            int typeCode = ((Number) typeObj).intValue();
            long c = ((Number) cntObj).longValue();
            total += c;
            if (Objects.equals(NotificationType.LIKE.getCode(), typeCode)) {
                like = c;
            } else if (Objects.equals(NotificationType.FAVORITE.getCode(), typeCode)) {
                favorite = c;
            } else if (Objects.equals(NotificationType.COMMENT.getCode(), typeCode)
                    || Objects.equals(NotificationType.MENTION.getCode(), typeCode)) {
                comment += c;
            } else if (Objects.equals(NotificationType.FOLLOW.getCode(), typeCode)) {
                follow = c;
            } else if (Objects.equals(NotificationType.SYSTEM.getCode(), typeCode)) {
                system = c;
            }
        }
        countMap.put("like", like);
        countMap.put("favorite", favorite);
        countMap.put("comment", comment);
        countMap.put("follow", follow);
        countMap.put("system", system);
        countMap.put("all", total);
        return countMap;
    }
}
