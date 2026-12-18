package com.huohuohuo.forum.enums;

public enum NotificationType {
    SYSTEM(1, "系统通知"),
    COMMENT(2, "评论通知"),
    MENTION(3, "@通知"),
    LIKE(4, "点赞通知"),
    FOLLOW(5, "关注通知"),
    FAVORITE(6, "收藏通知");

    private final Integer code;
    private final String desc;

    NotificationType(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
