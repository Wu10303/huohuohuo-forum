package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.annotation.AdminOnly;
import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.dto.DashboardStats;
import com.huohuohuo.forum.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @AdminOnly
    @GetMapping("/dashboard")
    public Result<DashboardStats> getDashboardStats() {
        try {
            return Result.success(adminService.getDashboardStats());
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @AdminOnly
    @GetMapping("/users")
    public Result<java.util.Map<String, Object>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(adminService.listUsers(keyword, page, size));
    }

    @AdminOnly
    @GetMapping("/posts")
    public Result<java.util.Map<String, Object>> listPosts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(adminService.listPosts(keyword, page, size));
    }

    @AdminOnly
    @PutMapping("/user/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminService.updateUserStatus(id, status);
        return Result.success(null);
    }

    @AdminOnly
    @PutMapping("/post/{id}/status")
    public Result<Void> updatePostStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminService.updatePostStatus(id, status);
        return Result.success(null);
    }

    @AdminOnly
    @PutMapping("/post/{id}/top")
    public Result<Void> updatePostTop(@PathVariable Long id, @RequestParam Integer isTop) {
        adminService.updatePostTop(id, isTop);
        return Result.success(null);
    }

    @AdminOnly
    @PutMapping("/post/{id}/featured")
    public Result<Void> updatePostFeatured(@PathVariable Long id, @RequestParam Integer isFeatured) {
        adminService.updatePostFeatured(id, isFeatured);
        return Result.success(null);
    }
}
