package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class ChatGroupMessage {
    private Long id;
    private Long groupId;
    private Long senderId;
    private String senderNickname;
    private String senderUsername;
    private String senderAvatar;
    private String content;
    private String msgType;
    private Date createTime;
}
