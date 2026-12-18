package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class Comment {
    private Long id;               // 评论ID
    private Long postId;           // 所属帖子ID
    private Long userId;           // 评论者ID
    private Long parentId;         // 父评论ID（楼层回复）
    private Long replyToUserId;    // 回复的目标用户ID
    private String content;        // 评论内容
    private Integer likeCount;     // 点赞数
    private Integer status;        // 状态(0:删除 1:正常)
    private Date createTime;       // 创建时间
    private Date updateTime;       // 更新时间

    /** 列表联表查询填充，非 forum_comment 表字段 */
    private String userNickname;
    private String userUsername;
    private String userAvatar;
    private Integer userPoints;
}
