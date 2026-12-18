package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.service.UserSocialService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserSocialController {

    private final UserSocialService userSocialService;

    @GetMapping("/{userId}/profile")
    public Result<Map<String, Object>> getProfile(@PathVariable Long userId, HttpServletRequest request) {
        try {
            Long currentUserId = (Long) request.getAttribute("userId");
            return Result.success(userSocialService.getUserProfile(userId, currentUserId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{userId}/posts")
    public Result<List<Post>> getUserPosts(@PathVariable Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        try {
            return Result.success(userSocialService.getUserPosts(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{userId}/following")
    public Result<List<User>> getFollowing(@PathVariable Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        try {
            return Result.success(userSocialService.getFollowing(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{userId}/followers")
    public Result<List<User>> getFollowers(@PathVariable Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        try {
            return Result.success(userSocialService.getFollowers(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{userId}/friends")
    public Result<List<User>> getFriends(@PathVariable Long userId,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        try {
            return Result.success(userSocialService.getFriends(userId, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
