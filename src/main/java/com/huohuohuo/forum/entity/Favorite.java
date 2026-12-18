package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class Favorite {
    private Long id;
    private Long postId;
    private Long userId;
    private Date createTime;
}
