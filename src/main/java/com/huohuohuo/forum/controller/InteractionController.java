package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.dto.UserFavoritePostItem;
import com.huohuohuo.forum.service.InteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/interaction")
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionService interactionService;

    @GetMapping("/post/{postId}/state")
    public Result<Map<String, Object>> postInteractionState(
            @PathVariable Long postId,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(interactionService.getPostInteractionState(postId, userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/post/{postId}/like")
    public Result<Boolean> likePost(@PathVariable Long postId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            boolean liked = interactionService.togglePostLike(postId, userId);
            return Result.success(liked);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/post/{postId}/favorite")
    public Result<Boolean> favoritePost(@PathVariable Long postId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            boolean favorited = interactionService.toggleFavorite(postId, userId);
            return Result.success(favorited);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/user/favorites")
    public Result<List<UserFavoritePostItem>> getUserFavorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(interactionService.getUserFavorites(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/user/{userId}/follow")
    public Result<Boolean> followUser(@PathVariable Long userId, HttpServletRequest request) {
        try {
            Long followerId = (Long) request.getAttribute("userId");
            boolean followed = interactionService.toggleFollow(userId, followerId);
            return Result.success(followed);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/user/{userId}/follow-stats")
    public Result<Map<String, Object>> getUserFollowStats(@PathVariable Long userId) {
        try {
            return Result.success(interactionService.getUserFollowStats(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
