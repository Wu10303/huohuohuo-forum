package com.huohuohuo.forum.enums;

public enum UserRole {
    ADMIN(1, "管理员"),
    MODERATOR(2, "版主"),
    USER(3, "普通用户"),
    BANNED(4, "封禁用户");

    private final Integer code;
    private final String desc;

    UserRole(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static UserRole fromCode(Integer code) {
        for (UserRole role : values()) {
            if (role.code.equals(code)) {
                return role;
            }
        }
        return USER;
    }
}
