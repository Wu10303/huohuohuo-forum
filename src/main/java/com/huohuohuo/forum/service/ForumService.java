package com.huohuohuo.forum.service;

import com.huohuohuo.forum.config.RankingProperties;
import com.huohuohuo.forum.entity.Category;
import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.CategoryMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.util.HtmlSanitizer;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ForumService {

    private final CategoryMapper categoryMapper;
    private final PostMapper postMapper;
    private final com.huohuohuo.forum.mapper.UserMapper userMapper;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final RankingProperties rankingProperties;

    public List<Category> getActiveCategories() {
        return categoryMapper.listActiveCategoriesWithStats();
    }

    public List<Post> getPostsByCategory(Integer categoryId, int page, int size) {
        List<Post> list = postMapper.listByCategory(categoryId, PageUtil.offset(page, size), PageUtil.limit(size));
        fillMissingPostAuthors(list);
        return list;
    }

    public List<Post> getRecentPosts(int limit) {
        List<Post> list = postMapper.getRecentPosts(limit);
        fillMissingPostAuthors(list);
        return list;
    }

    public List<Post> getExplorePosts(String sort, String keyword, int page, int size) {
        String safeKeyword = keyword == null ? "" : keyword.trim();
        String keywordLike = "%" + safeKeyword + "%";
        int offset = PageUtil.offset(page, size);
        int limit = PageUtil.limit(size);
        String safeSort = sort == null ? "recommend" : sort.toLowerCase(Locale.ROOT);
        List<Post> list;
        if ("latest".equals(safeSort)) {
            list = postMapper.listExploreLatest(safeKeyword, keywordLike, offset, limit);
        } else if ("hottest".equals(safeSort)) {
            list = postMapper.listExploreHottest(safeKeyword, keywordLike, offset, limit);
        } else if ("featured".equals(safeSort)) {
            list = postMapper.listExploreFeatured(safeKeyword, keywordLike, offset, limit);
        } else {
            // 半衰期配错（0 或负数）会让分母失效，这里回退到默认 72 小时
            double halfLifeHours = rankingProperties.getHalfLifeHours() > 0
                    ? rankingProperties.getHalfLifeHours() : 72.0;
            list = postMapper.listExploreRecommend(safeKeyword, keywordLike, offset, limit,
                    rankingProperties.getLikeWeight(),
                    rankingProperties.getReplyWeight(),
                    rankingProperties.getCollectWeight(),
                    rankingProperties.getShareWeight(),
                    rankingProperties.getViewWeight(),
                    rankingProperties.getFeaturedBoost(),
                    halfLifeHours);
        }
        fillMissingPostAuthors(list);
        return list;
    }

    public Post getPostById(Long postId) {
        Post post = postMapper.findById(postId);
        if (post != null) {
            fillMissingPostAuthors(Collections.singletonList(post));
        }
        return post;
    }

    /**
     * 发帖时写入作者快照；历史数据若 author 列为空，读接口会通过 {@link #fillMissingPostAuthors(List)} 用用户表补齐。
     */
    public Post createPost(Integer categoryId, Long userId, String title, String content, String imageUrls, String videoUrl) {
        HtmlSanitizer.assertSafe(title, "帖子标题");
        HtmlSanitizer.assertSafe(content, "帖子内容");
        title = sensitiveWordFilter.mask(title);
        content = sensitiveWordFilter.mask(content);
        User author = userMapper.findById(userId);
        if (author == null) {
            throw new RuntimeException("用户不存在");
        }
        Post post = new Post()
                .setCategoryId(categoryId)
                .setUserId(userId)
                .setTitle(title)
                .setContent(content)
                .setImageUrls(imageUrls)
                .setVideoUrl(videoUrl)
                .setAuthorNickname(displayName(author))
                .setAuthorAvatar(StringUtils.trimToNull(author.getAvatar()));

        postMapper.insert(post);
        
        // 发帖增加10积分（每日上限5次，即50分）
        int todayPosts = postMapper.countTodayPostsByUserId(userId);
        if (todayPosts <= 5) {
            userMapper.addPoints(userId, 10);
        }
        
        return post;
    }

    public void updatePost(Long postId, Long userId, String title, String content) {
        HtmlSanitizer.assertSafe(title, "帖子标题");
        HtmlSanitizer.assertSafe(content, "帖子内容");
        title = sensitiveWordFilter.mask(title);
        content = sensitiveWordFilter.mask(content);
        Post post = postMapper.findById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new RuntimeException("无权编辑此帖子");
        }

        post.setTitle(title);
        post.setContent(content);
        post.setUpdateTime(new Date());
        postMapper.update(post);
    }

    public void deletePost(Long postId, Long userId) {
        Post post = postMapper.findById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!post.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此帖子");
        }

        postMapper.deleteById(postId);
    }

    public void incrementViewCount(Long postId) {
        postMapper.incrementViewCount(postId);
    }

    public List<String> getTrendingTopics(Integer categoryId, int limit) {
        List<String> contents;
        if (categoryId == null || categoryId == 0) {
            contents = postMapper.getRecentPostContents(200);
        } else {
            contents = postMapper.getRecentPostContentsByCategory(categoryId, 200);
        }

        Map<String, Integer> topicCounts = new java.util.HashMap<>();
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("#([^#]+)#");
        
        for (String content : contents) {
            if (StringUtils.isBlank(content)) continue;
            java.util.regex.Matcher matcher = pattern.matcher(content);
            while (matcher.find()) {
                String topic = matcher.group(1).trim();
                if (topic.endsWith("[话题]")) {
                    topic = topic.substring(0, topic.length() - 4);
                }
                if (topic.length() > 0 && topic.length() < 30) {
                    topicCounts.put(topic, topicCounts.getOrDefault(topic, 0) + 1);
                }
            }
        }

        return topicCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /** 供个人主页帖子列表等复用：补全库中未存快照的作者展示字段 */
    public void fillMissingPostAuthors(List<Post> posts) {
        if (posts == null || posts.isEmpty()) {
            return;
        }
        List<Long> needIds = posts.stream()
                .filter(p -> p.getUserId() != null)
                .filter(p -> StringUtils.isBlank(p.getAuthorNickname()) || StringUtils.isBlank(p.getAuthorAvatar()))
                .map(Post::getUserId)
                .distinct()
                .collect(Collectors.toList());
        if (needIds.isEmpty()) {
            return;
        }
        List<User> users = userMapper.findByIds(needIds);
        Map<Long, User> byId = users.stream().filter(Objects::nonNull).collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
        for (Post p : posts) {
            if (p.getUserId() == null) {
                continue;
            }
            User u = byId.get(p.getUserId());
            if (u == null) {
                continue;
            }
            if (StringUtils.isBlank(p.getAuthorNickname())) {
                p.setAuthorNickname(displayName(u));
            }
            if (StringUtils.isBlank(p.getAuthorAvatar())) {
                p.setAuthorAvatar(StringUtils.trimToNull(u.getAvatar()));
            }
        }
    }

    private static String displayName(User u) {
        if (u == null) {
            return "用户";
        }
        if (StringUtils.isNotBlank(u.getNickname())) {
            return u.getNickname().trim();
        }
        if (StringUtils.isNotBlank(u.getUsername())) {
            return u.getUsername();
        }
        return "用户";
    }
}
