package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.DmMessage;
import com.huohuohuo.forum.entity.DmSession;
import com.huohuohuo.forum.mapper.DmMapper;
import com.huohuohuo.forum.mapper.GroupMapper;
import com.huohuohuo.forum.mapper.InteractionMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final DmMapper dmMapper;
    private final GroupMapper groupMapper;
    private final InteractionMapper interactionMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final RealtimePushService realtimePushService;
    private final SensitiveWordFilter sensitiveWordFilter;

    public Map<String, Object> getSummary(Long userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("notificationUnread", notificationService.getUnreadCount(userId));
        map.put("dmUnread", dmMapper.countUnread(userId));
        map.put("groupUnread", groupMapper.countUnread(userId));
        return map;
    }

    public List<Map<String, Object>> listDmSessions(Long userId, int page, int size) {
        return dmMapper.listSessions(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }

    @Transactional
    public Map<String, Object> listDmMessages(Long sessionId, Long userId, int page, int size) {
        DmSession session = dmMapper.findById(sessionId);
        if (session == null) {
            throw new RuntimeException("会话不存在");
        }
        if (!Objects.equals(session.getUserA(), userId) && !Objects.equals(session.getUserB(), userId)) {
            throw new RuntimeException("无权访问该会话");
        }

        List<DmMessage> messages = dmMapper.listMessages(sessionId, PageUtil.offset(page, size), PageUtil.limit(size));
        Collections.reverse(messages);
        dmMapper.markSessionRead(sessionId, userId);

        Map<String, Object> map = new HashMap<>();
        map.put("session", session);
        map.put("messages", messages);
        return map;
    }

    @Transactional
    public DmMessage sendDm(Long fromUserId, Long toUserId, String content) {
        if (toUserId == null) {
            throw new RuntimeException("请选择私信对象");
        }
        if (Objects.equals(fromUserId, toUserId)) {
            throw new RuntimeException("不能给自己发私信");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("消息内容不能为空");
        }
        if (userMapper.findById(toUserId) == null) {
            throw new RuntimeException("私信对象不存在");
        }
        // 私信正文统一打码后再写入会话尾与消息表，实时推送复用同一条已打码的消息
        String safeContent = sensitiveWordFilter.mask(content.trim());

        long userA = Math.min(fromUserId, toUserId);
        long userB = Math.max(fromUserId, toUserId);
        DmSession session = dmMapper.findSessionByPair(userA, userB);
        if (session == null) {
            session = new DmSession()
                    .setUserA(userA)
                    .setUserB(userB)
                    .setLastMessage(safeContent);
            dmMapper.insertSession(session);
        } else {
            dmMapper.updateSessionTail(session.getId(), safeContent);
        }

        // B站风格：非互关可私信，但在对方首次回复前，发起方最多只能发 1 条
        boolean following = interactionMapper.findFollow(fromUserId, toUserId) != null;
        boolean followedBy = interactionMapper.findFollow(toUserId, fromUserId) != null;
        if (!(following && followedBy)) {
            int receiverReplied = dmMapper.countBySessionAndSender(session.getId(), toUserId);
            if (receiverReplied == 0) {
                int senderSent = dmMapper.countBySessionAndSender(session.getId(), fromUserId);
                if (senderSent >= 1) {
                    throw new RuntimeException("对方未回复前，你只能发送 1 条消息");
                }
            }
        }

        DmMessage message = new DmMessage()
                .setSessionId(session.getId())
                .setSenderId(fromUserId)
                .setReceiverId(toUserId)
                .setContent(safeContent)
                .setMsgType("text");
        dmMapper.insertMessage(message);

        realtimePushService.pushDm(toUserId, message);
        return message;
    }
}
