package com.huohuohuo.forum.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 探索页「综合」推荐流的排序参数，全部可在 application.yml 的 forum.ranking 下调整，
 * 改完重启后端生效，无需改 SQL。
 *
 * <p>热度分 = 点赞*likeWeight + 评论*replyWeight + 收藏*collectWeight + 分享*shareWeight + 浏览*viewWeight，
 * 精华帖再乘 featuredBoost，最后按半衰期做指数衰减：
 * {@code score * EXP(-ln2 * 已发布小时数 / halfLifeHours)}。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "forum.ranking")
public class RankingProperties {

    /** 点赞权重：低成本互动 */
    private double likeWeight = 3.0;

    /** 评论权重：互动成本高，最能代表讨论价值 */
    private double replyWeight = 5.0;

    /** 收藏权重：代表内容有长期价值 */
    private double collectWeight = 4.0;

    /** 分享权重：能带来站外流量 */
    private double shareWeight = 6.0;

    /** 浏览权重：1 次点赞约等于 60 次浏览 */
    private double viewWeight = 0.05;

    /** 精华帖加成系数，1 表示不加成 */
    private double featuredBoost = 1.5;

    /** 衰减半衰期（小时）：每过这么久，热度分减半；设为 72 表示三天减半 */
    private double halfLifeHours = 72.0;
}
