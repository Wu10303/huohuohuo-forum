package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.Comment;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CommentMapper {

    @Select("SELECT c.id, c.post_id, c.user_id, c.parent_id, c.reply_to_user_id, c.content, " +
            "c.like_count, c.status, c.create_time, c.update_time, " +
            "u.nickname AS user_nickname, u.username AS user_username, u.avatar AS user_avatar, u.points AS user_points " +
            "FROM forum_comment c " +
            "LEFT JOIN sys_user u ON u.id = c.user_id AND u.status = 1 " +
            "WHERE c.post_id = #{postId} AND c.status = 1 ORDER BY c.create_time ASC")
    List<Comment> findByPostId(@Param("postId") Long postId);

    @Select("SELECT * FROM forum_comment WHERE id = #{id}")
    Comment findById(@Param("id") Long id);

    @Insert("INSERT INTO forum_comment(post_id, user_id, parent_id, reply_to_user_id, content, like_count, status, create_time, update_time) " +
            "VALUES(#{postId}, #{userId}, #{parentId}, #{replyToUserId}, #{content}, 0, 1, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Comment comment);

    @Update("UPDATE forum_comment SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLikeCount(@Param("id") Long id);

    @Update("UPDATE forum_comment SET like_count = like_count - 1 WHERE id = #{id}")
    int decrementLikeCount(@Param("id") Long id);

    @Update("UPDATE forum_comment SET status = 0 WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM forum_comment WHERE status = 1")
    long countPublishedComments();

    @Select("SELECT COUNT(*) FROM forum_comment WHERE user_id = #{userId} AND DATE(create_time) = CURDATE() AND status = 1")
    int countTodayCommentsByUserId(@Param("userId") Long userId);
}
