package com.huohuohuo.forum.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface HomeMapper {

    @Select("SELECT c.create_time AS createTime, COALESCE(NULLIF(TRIM(u.nickname), ''), u.username) AS displayName, " +
            "u.username AS username, p.title AS postTitle " +
            "FROM forum_comment c " +
            "INNER JOIN sys_user u ON u.id = c.user_id AND u.status = 1 " +
            "INNER JOIN forum_post p ON p.id = c.post_id AND p.status = 1 " +
            "WHERE c.status = 1 " +
            "ORDER BY c.create_time DESC LIMIT #{limit}")
    List<Map<String, Object>> listRecentCommentsForFeed(@Param("limit") int limit);

    @Select("SELECT p.create_time AS createTime, COALESCE(NULLIF(TRIM(u.nickname), ''), u.username) AS displayName, " +
            "u.username AS username, p.title AS postTitle " +
            "FROM forum_post p " +
            "INNER JOIN sys_user u ON u.id = p.user_id AND u.status = 1 " +
            "WHERE p.status = 1 " +
            "ORDER BY p.create_time DESC LIMIT #{limit}")
    List<Map<String, Object>> listRecentPostsForFeed(@Param("limit") int limit);
}
