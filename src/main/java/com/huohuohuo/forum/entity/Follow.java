package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class Follow {
    private Long id;
    private Long followerId;   // 关注者ID
    private Long followeeId;   // 被关注者ID
    private Date createTime;
}
