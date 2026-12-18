package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.InteractionMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserSocialService {

    private final UserMapper userMapper;
    private final InteractionMapper interactionMapper;
    private final PostMapper postMapper;
    private final ForumService forumService;

    public Map<String, Object> getUserProfile(Long targetUserId, Long currentUserId) {
        User target = userMapper.findById(targetUserId);
        if (target == null || target.getStatus() == 0) {
            throw new RuntimeException("用户不存在");
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("posts", postMapper.countByUser(targetUserId));
        stats.put("followers", interactionMapper.countFollowers(targetUserId));
        stats.put("following", interactionMapper.countFollowing(targetUserId));
        stats.put("friends", interactionMapper.countMutualFriends(targetUserId));

        Map<String, Object> relation = new HashMap<>();
        boolean self = currentUserId != null && currentUserId.equals(targetUserId);
        relation.put("self", self);
        if (!self && currentUserId != null) {
            boolean following = interactionMapper.findFollow(currentUserId, targetUserId) != null;
            boolean followedBy = interactionMapper.findFollow(targetUserId, currentUserId) != null;
            relation.put("following", following);
            relation.put("followedBy", followedBy);
            relation.put("friend", following && followedBy);
        } else {
            relation.put("following", false);
            relation.put("followedBy", false);
            relation.put("friend", false);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("user", target);
        result.put("stats", stats);
        result.put("relation", relation);
        return result;
    }

    public List<Post> getUserPosts(Long userId, int page, int size) {
        List<Post> list = postMapper.listByUser(userId, PageUtil.offset(page, size), PageUtil.limit(size));
        forumService.fillMissingPostAuthors(list);
        return list;
    }

    public List<User> getFollowing(Long userId, int page, int size) {
        return interactionMapper.listFollowingUsers(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }

    public List<User> getFollowers(Long userId, int page, int size) {
        return interactionMapper.listFollowerUsers(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }

    public List<User> getFriends(Long userId, int page, int size) {
        return interactionMapper.listMutualFriends(userId, PageUtil.offset(page, size), PageUtil.limit(size));
    }
}
