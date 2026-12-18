package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class DmSession {
    private Long id;
    private Long userA;
    private Long userB;
    private String lastMessage;
    private Date lastTime;
    private Date createTime;
}
