package com.huohuohuo.forum.controller;

import com.huohuohuo.forum.common.Result;
import com.huohuohuo.forum.entity.Category;
import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.service.ForumService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/forum")
@RequiredArgsConstructor
public class ForumController {

    private final ForumService forumService;

    @GetMapping("/categories")
    public Result<List<Category>> getCategories() {
        return Result.success(forumService.getActiveCategories());
    }

    @GetMapping("/posts/recent")
    public Result<List<Post>> getRecentPosts(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(forumService.getRecentPosts(limit));
    }

    @GetMapping("/topics/trending")
    public Result<List<String>> getTrendingTopics(
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(defaultValue = "15") int limit) {
        return Result.success(forumService.getTrendingTopics(categoryId, limit));
    }

    @GetMapping("/posts/explore")
    public Result<List<Post>> getExplorePosts(
            @RequestParam(defaultValue = "recommend") String sort,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(forumService.getExplorePosts(sort, keyword, page, size));
    }

    @GetMapping("/category/{categoryId}/posts")
    public Result<List<Post>> getPosts(
            @PathVariable Integer categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(forumService.getPostsByCategory(categoryId, page, size));
    }

    @GetMapping("/post/{postId}")
    public Result<Post> getPost(@PathVariable Long postId) {
        try {
            Post post = forumService.getPostById(postId);
            if (post == null) {
                return Result.error("帖子不存在");
            }
            forumService.incrementViewCount(postId);
            return Result.success(post);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/post")
    public Result<Post> createPost(
            @RequestParam Integer categoryId,
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(required = false) String imageUrls,
            @RequestParam(required = false) String videoUrl,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            Post post = forumService.createPost(categoryId, userId, title, content, imageUrls, videoUrl);
            return Result.success(post);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/post/{postId}")
    public Result<Void> updatePost(
            @PathVariable Long postId,
            @RequestParam String title,
            @RequestParam String content,
            HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            forumService.updatePost(postId, userId, title, content);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/post/{postId}")
    public Result<Void> deletePost(@PathVariable Long postId, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            forumService.deletePost(postId, userId);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
