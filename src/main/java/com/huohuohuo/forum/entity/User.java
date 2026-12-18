package com.huohuohuo.forum.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Accessors(chain = true)
public class User {
    private Long id;            // 用户ID
    private String username;    // 登录名
    @JsonIgnore
    private String password;    // 密码
    private String nickname;    // 显示昵称
    private String avatar;      // 头像地址
    @JsonIgnore
    private String email;       // 邮箱
    @JsonIgnore
    private String phone;       // 手机号
    private Integer role;       // 角色(1:管理员 2:版主 3:普通用户 4:封禁)
    private Integer points;     // 积分
    private Integer status;     // 账户状态(0:禁用 1:正常)
    private Date createTime;    // 注册时间
    private Date updateTime;    // 最后更新
    /** 最后活跃（登录、带 token 访问等，用于近期在线统计） */
    private Date lastActiveAt;
    @JsonIgnore
    private String salt;        // 密码盐值
}
