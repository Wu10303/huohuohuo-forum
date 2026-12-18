package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.ChatGroup;
import com.huohuohuo.forum.entity.ChatGroupMember;
import com.huohuohuo.forum.entity.ChatGroupMessage;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.GroupMapper;
import com.huohuohuo.forum.mapper.InteractionMapper;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class GroupChatService {

    private final GroupMapper groupMapper;
    private final InteractionMapper interactionMapper;
    private final RealtimePushService realtimePushService;
    private final SensitiveWordFilter sensitiveWordFilter;

    @Transactional
    public ChatGroup createGroup(Long ownerId, String name, List<Long> memberIds) {
        if (name == null || name.trim().isEmpty()) {
            throw new RuntimeException("群名称不能为空");
        }

        ChatGroup group = new ChatGroup()
                .setName(sensitiveWordFilter.mask(name.trim()))
                .setOwnerId(ownerId)
                .setStatus(1);
        groupMapper.insertGroup(group);

        groupMapper.insertMember(new ChatGroupMember().setGroupId(group.getId()).setUserId(ownerId).setRole(1));
        if (memberIds != null) {
            for (Long memberId : new HashSet<>(memberIds)) {
                if (memberId != null && !memberId.equals(ownerId)) {
                    groupMapper.insertMember(new ChatGroupMember().setGroupId(group.getId()).setUserId(memberId).setRole(3));
                }
            }
        }
        return group;
    }

    public void joinGroup(Long groupId, Long userId) {
        ChatGroup group = groupMapper.findGroup(groupId);
        if (group == null) throw new RuntimeException("群不存在");
        ChatGroupMember member = groupMapper.findMember(groupId, userId);
        if (member != null) return;
        groupMapper.insertMember(new ChatGroupMember().setGroupId(groupId).setUserId(userId).setRole(3));
    }

    public List<Map<String, Object>> listGroups(Long userId) {
        return groupMapper.listUserGroups(userId);
    }

    public List<Map<String, Object>> listMembers(Long groupId, Long userId) {
        ChatGroupMember member = groupMapper.findMember(groupId, userId);
        if (member == null) {
            throw new RuntimeException("你不在该群中");
        }
        return groupMapper.listGroupMembers(groupId);
    }

    @Transactional
    public List<ChatGroupMessage> listMessages(Long groupId, Long userId, int page, int size) {
        ChatGroupMember member = groupMapper.findMember(groupId, userId);
        if (member == null) {
            throw new RuntimeException("你不在该群中");
        }
        List<ChatGroupMessage> messages = groupMapper.listMessages(groupId, PageUtil.offset(page, size), PageUtil.limit(size));
        Collections.reverse(messages);
        groupMapper.updateLastRead(groupId, userId);
        return messages;
    }

    @Transactional
    public ChatGroupMessage sendMessage(Long groupId, Long userId, String content) {
        ChatGroupMember member = groupMapper.findMember(groupId, userId);
        if (member == null) {
            throw new RuntimeException("你不在该群中");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("消息内容不能为空");
        }
        ChatGroupMessage message = new ChatGroupMessage()
                .setGroupId(groupId)
                .setSenderId(userId)
                .setContent(sensitiveWordFilter.mask(content.trim()))
                .setMsgType("text");
        groupMapper.insertGroupMessage(message);

        List<Long> memberIds = groupMapper.listMemberUserIds(groupId);
        realtimePushService.pushGroup(groupId, memberIds, message);
        return message;
    }

    private void assertGroupOwner(Long groupId, Long operatorId) {
        ChatGroup group = groupMapper.findGroup(groupId);
        if (group == null) {
            throw new RuntimeException("群不存在");
        }
        if (!Objects.equals(group.getOwnerId(), operatorId)) {
            throw new RuntimeException("只有群主可以邀请粉丝入群");
        }
    }

    /**
     * 可邀请进群的粉丝：关注了群主、且尚未在本群内。
     */
    public List<User> listInviteCandidates(Long groupId, Long operatorId) {
        assertGroupOwner(groupId, operatorId);
        List<User> followers = interactionMapper.listFollowerUsers(operatorId, 0, 500);
        if (followers == null || followers.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> memberIds = groupMapper.listMemberUserIds(groupId);
        Set<Long> inGroup = new HashSet<>(memberIds != null ? memberIds : Collections.emptyList());
        List<User> out = new ArrayList<>();
        for (User u : followers) {
            if (u != null && u.getId() != null && !inGroup.contains(u.getId())) {
                out.add(u);
            }
        }
        return out;
    }

    /**
     * 群主将粉丝拉入群聊；仅当对方关注群主时允许加入。
     */
    @Transactional
    public Map<String, Object> inviteFollowers(Long groupId, Long operatorId, List<Long> userIds) {
        ChatGroup group = groupMapper.findGroup(groupId);
        if (group == null) {
            throw new RuntimeException("群不存在");
        }
        if (!Objects.equals(group.getOwnerId(), operatorId)) {
            throw new RuntimeException("只有群主可以邀请粉丝入群");
        }
        if (userIds == null || userIds.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("addedCount", 0);
            empty.put("skipped", Collections.emptyList());
            return empty;
        }
        int added = 0;
        List<String> skipped = new ArrayList<>();
        Long ownerId = group.getOwnerId();
        for (Long uid : new LinkedHashSet<>(userIds)) {
            if (uid == null || uid.equals(ownerId)) {
                continue;
            }
            if (groupMapper.findMember(groupId, uid) != null) {
                skipped.add("用户 " + uid + " 已在群内");
                continue;
            }
            if (interactionMapper.findFollow(uid, ownerId) == null) {
                skipped.add("用户 " + uid + " 未关注你");
                continue;
            }
            groupMapper.insertMember(new ChatGroupMember().setGroupId(groupId).setUserId(uid).setRole(3));
            added++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("addedCount", added);
        result.put("skipped", skipped);
        return result;
    }
}
