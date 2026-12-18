package com.huohuohuo.forum.util;

/**
 * 分页参数归一化：对外分页接口统一经过这里，
 * 避免 page=0 产生负 offset、size 过大导致一次性拉全表。
 */
public final class PageUtil {

    /** 单页最大条数 */
    public static final int MAX_SIZE = 50;

    private PageUtil() {
    }

    /** 归一化后的单页条数，范围 [1, MAX_SIZE] */
    public static int limit(int size) {
        return Math.min(Math.max(size, 1), MAX_SIZE);
    }

    /** 归一化后的偏移量，page < 1 时按第 1 页处理 */
    public static int offset(int page, int size) {
        return (Math.max(page, 1) - 1) * limit(size);
    }
}
