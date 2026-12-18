package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class Notification {
    private Long id;
    private Long userId;           // 接收者ID
    private Integer type;          // 类型(1:系统通知 2:评论通知 3:@通知 4:点赞通知 5:关注通知)
    private String title;          // 标题
    private String content;        // 内容
    private Long relatedId;        // 关联ID(帖子ID、评论ID等)
    private Integer isRead;        // 是否已读(0:未读 1:已读)
    private Date createTime;
}
