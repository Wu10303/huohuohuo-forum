package com.huohuohuo.forum.dto;

import lombok.Data;

import java.util.Date;

/** 个人中心「我的收藏」列表项：帖子摘要 + 收藏时间 */
@Data
public class UserFavoritePostItem {
    private Long id;
    private String title;
    private String authorNickname;
    private Integer viewCount;
    private Integer replyCount;
    private Date favoritedAt;
}
