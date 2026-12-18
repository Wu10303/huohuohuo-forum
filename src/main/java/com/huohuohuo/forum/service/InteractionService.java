package com.huohuohuo.forum.service;

import com.huohuohuo.forum.dto.UserFavoritePostItem;
import com.huohuohuo.forum.entity.Favorite;
import com.huohuohuo.forum.entity.Follow;
import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.entity.PostLike;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.enums.NotificationType;
import com.huohuohuo.forum.mapper.InteractionMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InteractionService {

    private final InteractionMapper interactionMapper;
    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Transactional
    public boolean togglePostLike(Long postId, Long userId) {
        PostLike existingLike = interactionMapper.findPostLike(postId, userId);
        if (existingLike != null) {
            interactionMapper.deletePostLike(postId, userId);
            postMapper.decrementLikeCount(postId);
            return false;
        } else {
            interactionMapper.insertPostLike(postId, userId);
            postMapper.incrementLikeCount(postId);
            Post post = postMapper.findById(postId);
            if (post != null && post.getUserId() != null && !post.getUserId().equals(userId)) {
                notificationService.createNotification(
                        post.getUserId(),
                        NotificationType.LIKE,
                        "收到新的点赞",
                        "你的帖子收到了一个赞",
                        postId
                );
                // 被点赞，作者增加1积分
                userMapper.addPoints(post.getUserId(), 1);
            }
            return true;
        }
    }

    @Transactional
    public boolean toggleFavorite(Long postId, Long userId) {
        Favorite existingFavorite = interactionMapper.findFavorite(postId, userId);
        if (existingFavorite != null) {
            interactionMapper.deleteFavorite(postId, userId);
            return false;
        } else {
            interactionMapper.insertFavorite(postId, userId);
            Post post = postMapper.findById(postId);
            if (post != null && post.getUserId() != null && !post.getUserId().equals(userId)) {
                notificationService.createNotification(
                        post.getUserId(),
                        NotificationType.FAVORITE,
                        "帖子被收藏",
                        "你的帖子被收藏了",
                        postId
                );
            }
            return true;
        }
    }

    public List<UserFavoritePostItem> getUserFavorites(Long userId, int page, int size) {
        return interactionMapper.findUserFavoritePosts(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }

    /** 当前用户对帖子的点赞/收藏状态（未登录则全为 false） */
    public Map<String, Object> getPostInteractionState(Long postId, Long userId) {
        Map<String, Object> m = new HashMap<>();
        if (userId == null || postId == null) {
            m.put("liked", false);
            m.put("favorited", false);
            return m;
        }
        m.put("liked", interactionMapper.findPostLike(postId, userId) != null);
        m.put("favorited", interactionMapper.findFavorite(postId, userId) != null);
        return m;
    }

    @Transactional
    public boolean toggleFollow(Long followeeId, Long followerId) {
        if (followeeId == null || followerId == null) {
            throw new RuntimeException("参数错误");
        }
        if (followeeId.equals(followerId)) {
            throw new RuntimeException("不能关注自己");
        }
        Follow existingFollow = interactionMapper.findFollow(followerId, followeeId);
        if (existingFollow != null) {
            interactionMapper.deleteFollow(followerId, followeeId);
            return false;
        } else {
            interactionMapper.insertFollow(followerId, followeeId);
            if (!followeeId.equals(followerId)) {
                User follower = userMapper.findById(followerId);
                String label = "有人";
                if (follower != null) {
                    if (StringUtils.isNotBlank(follower.getNickname())) {
                        label = follower.getNickname();
                    } else if (StringUtils.isNotBlank(follower.getUsername())) {
                        label = follower.getUsername();
                    }
                }
                notificationService.createNotification(
                        followeeId,
                        NotificationType.FOLLOW,
                        "新增关注",
                        label + " 关注了你",
                        followerId
                );
            }
            return true;
        }
    }

    public Map<String, Object> getUserFollowStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("followers", interactionMapper.countFollowers(userId));
        stats.put("following", interactionMapper.countFollowing(userId));
        return stats;
    }
}
