package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 论坛分区数据访问层
 */
@Mapper
public interface CategoryMapper {
    
    // 获取所有可用分区，并联合查询出该分区下的主题数(帖子数)和帖子总数(回复数+主题数)
    @Select("SELECT c.*, " +
            "(SELECT COUNT(*) FROM forum_post p WHERE p.category_id = c.id AND p.status = 1) AS thread_count, " +
            "(SELECT SUM(reply_count) FROM forum_post p WHERE p.category_id = c.id AND p.status = 1) AS reply_total " +
            "FROM forum_category c WHERE c.status = 1 ORDER BY c.sort_order DESC")
    List<Category> listActiveCategoriesWithStats();
}
