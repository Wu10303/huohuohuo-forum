package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class DmMessage {
    private Long id;
    private Long sessionId;
    private Long senderId;
    private Long receiverId;
    private String content;
    private String msgType;
    private Integer isRead;
    private Date createTime;
}
