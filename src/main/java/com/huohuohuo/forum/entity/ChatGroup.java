package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class ChatGroup {
    private Long id;
    private String name;
    private Long ownerId;
    private String avatar;
    private String announcement;
    private Integer status;
    private Date createTime;
}
