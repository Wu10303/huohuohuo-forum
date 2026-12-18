package com.huohuohuo.forum.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 论坛分区实体 (游戏区、美食区等)
 */
@Data
@Accessors(chain = true) // 开启链式调用
public class Category {
    private Integer id;          // 分区ID
    private String name;         // 分区名称
    private String description;  // 简短描述
    private Integer sortOrder;   // 显示排序
    private Integer status;      // 状态控制
    private Date createTime;     // 创建时间

    // 辅助字段：用于统计
    private Integer threadCount; // 该分区下的主题数量
    private Integer replyTotal;  // 该分区下所有主题的回复总数
}
