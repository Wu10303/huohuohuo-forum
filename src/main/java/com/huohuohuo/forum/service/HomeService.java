package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.enums.UserRole;
import com.huohuohuo.forum.mapper.CommentMapper;
import com.huohuohuo.forum.mapper.HomeMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HomeService {

    private final UserMapper userMapper;
    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final HomeMapper homeMapper;

    private static final Locale CN = Locale.CHINA;

    /**
     * 首页右侧边栏：社区统计、积分榜、全站动态（均来自数据库聚合）。
     */
    public Map<String, Object> buildHomeSidebar() {
        Map<String, Object> result = new HashMap<>(4);
        result.put("forumStats", buildForumStats());
        result.put("topMembers", buildTopMembers(10));
        result.put("recentActivities", buildRecentActivities(12));
        return result;
    }

    private Map<String, Object> buildForumStats() {
        int members = Math.max(0, userMapper.countActiveUsers());
        long threads = Math.max(0L, postMapper.countPublishedPosts());
        long replies = Math.max(0L, commentMapper.countPublishedComments());
        long totalPieces = threads + replies;
        int newToday = Math.max(0, userMapper.countNewUsersToday());
        int recentOnline = Math.max(0, userMapper.countActiveWithinMinutes(15));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalMembers", fmtNumber(members));
        stats.put("totalThreads", fmtNumber(threads));
        stats.put("totalPosts", fmtNumber(totalPieces));
        stats.put("onlineUsers", fmtNumber(recentOnline));
        stats.put("newMembersToday", newToday);
        return stats;
    }

    private String fmtNumber(long n) {
        return NumberFormat.getNumberInstance(CN).format(n);
    }

    private List<Map<String, Object>> buildTopMembers(int limit) {
        List<User> users = userMapper.listTopByPoints(limit);
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getId());
            m.put("name", pickDisplayName(u));
            m.put("role", UserRole.fromCode(u.getRole()).getDesc());
            m.put("avatar", u.getAvatar() != null ? u.getAvatar() : "");
            m.put("points", fmtPoints(u.getPoints()));
            out.add(m);
        }
        return out;
    }

    private String pickDisplayName(User u) {
        if (u.getNickname() != null && !u.getNickname().trim().isEmpty()) {
            return u.getNickname().trim();
        }
        return u.getUsername() != null ? u.getUsername() : "用户";
    }

    private String fmtPoints(Integer points) {
        int p = points == null ? 0 : points;
        if (p < 1000) {
            return NumberFormat.getNumberInstance(CN).format(p);
        }
        double k = p / 1000.0;
        if (k < 10) {
            return String.format(Locale.US, "%.1fk", k);
        }
        return String.format(Locale.US, "%.0fk", k);
    }

    private List<Map<String, Object>> buildRecentActivities(int limit) {
        List<Map<String, Object>> commentRows = homeMapper.listRecentCommentsForFeed(15);
        List<Map<String, Object>> postRows = homeMapper.listRecentPostsForFeed(15);

        List<FeedEntry> merged = new ArrayList<>();
        for (Map<String, Object> row : commentRows) {
            merged.add(FeedEntry.comment(row));
        }
        for (Map<String, Object> row : postRows) {
            merged.add(FeedEntry.post(row));
        }

        return merged.stream()
                .filter(e -> e.getTime() != null)
                .sorted(Comparator.comparing(FeedEntry::getTime).reversed())
                .limit(limit)
                .map(FeedEntry::toActivityMap)
                .collect(Collectors.toList());
    }

    private static class FeedEntry {
        private final Date time;
        private final String user;
        private final String action;
        private final String target;

        FeedEntry(Date time, String user, String action, String target) {
            this.time = time;
            this.user = user;
            this.action = action;
            this.target = target;
        }

        static FeedEntry comment(Map<String, Object> row) {
            Date t = convertToDate(row.get("createTime"));
            String user = str(row.get("displayName"));
            String title = str(row.get("postTitle"));
            return new FeedEntry(t, user, "回复了帖子", "《" + title + "》");
        }

        static FeedEntry post(Map<String, Object> row) {
            Date t = convertToDate(row.get("createTime"));
            String user = str(row.get("displayName"));
            String title = str(row.get("postTitle"));
            return new FeedEntry(t, user, "发布了主题", "《" + title + "》");
        }

        Date getTime() {
            return time;
        }

        Map<String, Object> toActivityMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("user", user);
            m.put("action", action);
            m.put("target", target);
            m.put("time", formatRelativeTime(time));
            return m;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static Date convertToDate(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Date) {
            return (Date) v;
        }
        if (v instanceof java.sql.Timestamp) {
            return new Date(((java.sql.Timestamp) v).getTime());
        }
        return null;
    }

    private static String formatRelativeTime(Date date) {
        if (date == null) {
            return "";
        }
        long diffMs = System.currentTimeMillis() - date.getTime();
        if (diffMs < 0) {
            return "刚刚";
        }
        long sec = diffMs / 1000;
        if (sec < 45) {
            return "刚刚";
        }
        long min = sec / 60;
        if (min < 60) {
            return min + "分钟前";
        }
        long hour = min / 60;
        if (hour < 24) {
            return hour + "小时前";
        }
        long day = hour / 24;
        if (day < 7) {
            return day + "天前";
        }
        long week = day / 7;
        if (week < 5) {
            return week + "周前";
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
