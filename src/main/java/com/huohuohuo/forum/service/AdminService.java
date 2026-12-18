package com.huohuohuo.forum.service;

import com.huohuohuo.forum.dto.DashboardStats;
import com.huohuohuo.forum.mapper.AdminMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminMapper adminMapper;
    private final UserMapper userMapper;
    private final PostMapper postMapper;

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        stats.setTotalUsers(adminMapper.getTotalUsers());
        stats.setTotalPosts(adminMapper.getTotalPosts());
        stats.setTotalComments(adminMapper.getTotalComments());
        stats.setTodayNewUsers(adminMapper.getTodayNewUsers());
        stats.setTodayNewPosts(adminMapper.getTodayNewPosts());
        stats.setActiveUsers(adminMapper.getActiveUsers());
        return stats;
    }

    public java.util.Map<String, Object> listUsers(String keyword, int page, int size) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", adminMapper.countUsers(keyword));
        result.put("list", adminMapper.listUsers(keyword, PageUtil.offset(page, size), PageUtil.limit(size)));
        return result;
    }

    public java.util.Map<String, Object> listPosts(String keyword, int page, int size) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", adminMapper.countPosts(keyword));
        result.put("list", adminMapper.listPosts(keyword, PageUtil.offset(page, size), PageUtil.limit(size)));
        return result;
    }

    public void updateUserStatus(Long userId, Integer status) {
        com.huohuohuo.forum.entity.User user = userMapper.findById(userId);
        if (user != null) {
            user.setStatus(status);
            userMapper.updateStatus(userId, status);
        }
    }

    public void updatePostStatus(Long postId, Integer status) {
        com.huohuohuo.forum.entity.Post post = postMapper.findById(postId);
        if (post != null) {
            post.setStatus(status);
            postMapper.updateStatus(postId, status);
        }
    }

    public void updatePostTop(Long postId, Integer isTop) {
        com.huohuohuo.forum.entity.Post post = postMapper.findById(postId);
        if (post != null) {
            postMapper.updateIsTop(postId, isTop);
        }
    }

    public void updatePostFeatured(Long postId, Integer isFeatured) {
        com.huohuohuo.forum.entity.Post post = postMapper.findById(postId);
        if (post != null) {
            postMapper.updateIsFeatured(postId, isFeatured);
        }
    }
}
