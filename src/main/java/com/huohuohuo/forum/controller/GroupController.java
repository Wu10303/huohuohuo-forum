package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.entity.ChatGroup;
import com.huohuohuo.forum.entity.ChatGroupMessage;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.service.GroupChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/group")
@RequiredArgsConstructor
public class GroupController {

    private final GroupChatService groupChatService;

    @PostMapping("/create")
    public Result<ChatGroup> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            String name = body.get("name") == null ? "" : body.get("name").toString();
            List<Long> memberIds = new ArrayList<>();
            Object raw = body.get("memberIds");
            if (raw instanceof List) {
                for (Object v : (List<?>) raw) {
                    if (v != null) memberIds.add(Long.valueOf(v.toString()));
                }
            }
            return Result.success(groupChatService.createGroup(userId, name, memberIds));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{groupId}/join")
    public Result<Void> join(@PathVariable Long groupId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            groupChatService.joinGroup(groupId, userId);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(groupChatService.listGroups(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{groupId}/messages")
    public Result<List<ChatGroupMessage>> messages(
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "30") int size,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(groupChatService.listMessages(groupId, userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{groupId}/members")
    public Result<List<Map<String, Object>>> members(@PathVariable Long groupId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(groupChatService.listMembers(groupId, userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{groupId}/send")
    public Result<ChatGroupMessage> send(@PathVariable Long groupId,
                                         @RequestBody Map<String, Object> body,
                                         HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            String content = body.get("content") == null ? "" : body.get("content").toString();
            return Result.success(groupChatService.sendMessage(groupId, userId, content));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 群主可见：尚未入群的粉丝列表，用于拉人入群 */
    @GetMapping("/{groupId}/invite-candidates")
    public Result<List<User>> inviteCandidates(@PathVariable Long groupId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(groupChatService.listInviteCandidates(groupId, userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /** 群主将粉丝拉入本群 */
    @PostMapping("/{groupId}/invite-followers")
    public Result<Map<String, Object>> inviteFollowers(@PathVariable Long groupId,
                                                       @RequestBody Map<String, Object> body,
                                                       HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            List<Long> userIds = new ArrayList<>();
            Object raw = body.get("userIds");
            if (raw instanceof List) {
                for (Object v : (List<?>) raw) {
                    if (v != null) {
                        userIds.add(Long.valueOf(v.toString()));
                    }
                }
            }
            return Result.success(groupChatService.inviteFollowers(groupId, userId, userIds));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
