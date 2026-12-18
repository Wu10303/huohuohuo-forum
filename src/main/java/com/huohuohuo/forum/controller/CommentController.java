package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.entity.Comment;
import com.huohuohuo.forum.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/post/{postId}")
    public Result<List<Comment>> getComments(@PathVariable Long postId) {
        return Result.success(commentService.getCommentsByPostId(postId));
    }

    @PostMapping
    public Result<Comment> createComment(
            @RequestParam Long postId,
            @RequestParam String content,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) Long replyToUserId,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Comment comment = commentService.createComment(postId, userId, content, parentId, replyToUserId);
            return Result.success(comment);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{commentId}/like")
    public Result<Boolean> likeComment(@PathVariable Long commentId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            boolean liked = commentService.toggleLikeComment(commentId, userId);
            return Result.success(liked);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{commentId}")
    public Result<Void> deleteComment(@PathVariable Long commentId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            boolean success = commentService.deleteComment(commentId, userId);
            return success ? Result.success(null) : Result.error("删除失败");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
