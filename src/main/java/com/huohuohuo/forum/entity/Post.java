package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 论坛帖子实体
 */
@Data
@Accessors(chain = true) // 开启链式调用
public class Post {
    private Long id;           // 帖子ID
    private Integer categoryId;// 所属分区
    private Long userId;       // 发布者ID
    private String title;      // 帖子标题
    private String content;    // 帖子正文
    private Integer viewCount; // 阅读量
    private Integer replyCount;// 回复数
    private Integer likeCount; // 点赞数
    private Integer collectCount; // 收藏数
    private Integer shareCount;   // 分享数
    private String postType;      // 帖子类型(视频/图集)
    private String xhsPostId;     // 小红书笔记ID
    private String xhsPostUrl;    // 小红书笔记URL
    private String authorNickname;// 作者昵称
    private String authorAvatar;  // 作者头像
    private Integer authorPoints; // 作者积分（联表查询）
    private String videoCoverUrl; // 视频封面
    private String videoUrl;      // 视频地址
    private String imageUrls;     // 图片地址列表
    private String tags;          // 标签
    private String ipLocation;    // IP归属地
    private Integer isTop;     // 置顶标识
    private Integer isFeatured;// 精华标识
    private Integer status;    // 帖子状态
    private Date createTime;   // 发布时间
    private Date updateTime;   // 最后修改
}
