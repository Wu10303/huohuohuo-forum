package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.entity.DmMessage;
import com.huohuohuo.forum.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(messageService.getSummary(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/dm/sessions")
    public Result<List<Map<String, Object>>> dmSessions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(messageService.listDmSessions(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/dm/{sessionId}/messages")
    public Result<Map<String, Object>> dmMessages(
            @PathVariable Long sessionId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "30") int size,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(messageService.listDmMessages(sessionId, userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/dm/send")
    public Result<DmMessage> sendDm(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Long toUserId = body.get("toUserId") == null ? null : Long.valueOf(body.get("toUserId").toString());
            String content = body.get("content") == null ? "" : body.get("content").toString();
            return Result.success(messageService.sendDm(userId, toUserId, content));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
