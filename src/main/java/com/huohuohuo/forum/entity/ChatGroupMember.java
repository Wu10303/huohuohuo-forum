package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class ChatGroupMember {
    private Long id;
    private Long groupId;
    private Long userId;
    private Integer role;
    private Date lastReadAt;
    private Date joinTime;
}
