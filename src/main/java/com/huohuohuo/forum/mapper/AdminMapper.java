package com.huohuohuo.forum.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AdminMapper {

    @Select("SELECT COUNT(*) FROM sys_user")
    Integer getTotalUsers();

    @Select("SELECT COUNT(*) FROM forum_post WHERE status = 1")
    Integer getTotalPosts();

    @Select("SELECT COUNT(*) FROM forum_comment WHERE status = 1")
    Integer getTotalComments();

    @Select("SELECT COUNT(*) FROM sys_user WHERE DATE(create_time) = CURDATE()")
    Integer getTodayNewUsers();

    @Select("SELECT COUNT(*) FROM forum_post WHERE DATE(create_time) = CURDATE()")
    Integer getTodayNewPosts();

    @Select("SELECT COUNT(DISTINCT user_id) FROM forum_post WHERE DATE(create_time) >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)")
    Integer getActiveUsers();

    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_user " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'> " +
            "    AND (username LIKE CONCAT('%',#{keyword},'%') OR nickname LIKE CONCAT('%',#{keyword},'%')) " +
            "  </if>" +
            "</where>" +
            "</script>")
    Integer countUsers(@org.apache.ibatis.annotations.Param("keyword") String keyword);

    @Select("<script>" +
            "SELECT * FROM sys_user " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'> " +
            "    AND (username LIKE CONCAT('%',#{keyword},'%') OR nickname LIKE CONCAT('%',#{keyword},'%')) " +
            "  </if>" +
            "</where>" +
            "ORDER BY create_time DESC LIMIT #{offset}, #{limit}" +
            "</script>")
    java.util.List<com.huohuohuo.forum.entity.User> listUsers(@org.apache.ibatis.annotations.Param("keyword") String keyword, @org.apache.ibatis.annotations.Param("offset") int offset, @org.apache.ibatis.annotations.Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) FROM forum_post " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'> " +
            "    AND (title LIKE CONCAT('%',#{keyword},'%') OR content LIKE CONCAT('%',#{keyword},'%')) " +
            "  </if>" +
            "</where>" +
            "</script>")
    Integer countPosts(@org.apache.ibatis.annotations.Param("keyword") String keyword);

    @Select("<script>" +
            "SELECT * FROM forum_post " +
            "<where>" +
            "  <if test='keyword != null and keyword != \"\"'> " +
            "    AND (title LIKE CONCAT('%',#{keyword},'%') OR content LIKE CONCAT('%',#{keyword},'%')) " +
            "  </if>" +
            "</where>" +
            "ORDER BY create_time DESC LIMIT #{offset}, #{limit}" +
            "</script>")
    java.util.List<com.huohuohuo.forum.entity.Post> listPosts(@org.apache.ibatis.annotations.Param("keyword") String keyword, @org.apache.ibatis.annotations.Param("offset") int offset, @org.apache.ibatis.annotations.Param("limit") int limit);
}
