package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.Notification;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface NotificationMapper {

    /** 未读优先，避免「最近 200 条全是已读」时更旧的未读不出现在列表但角标仍计数 */
    @Select("SELECT * FROM notification WHERE user_id = #{userId} ORDER BY is_read ASC, create_time DESC LIMIT #{offset}, #{size}")
    List<Notification> findByUserId(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM notification WHERE user_id = #{userId} AND (is_read = 0 OR is_read IS NULL)")
    int countUnread(@Param("userId") Long userId);

    /** 各类型未读数（全表聚合，与角标一致） */
    @Select("SELECT type, COUNT(*) AS cnt FROM notification WHERE user_id = #{userId} AND (is_read = 0 OR is_read IS NULL) GROUP BY type")
    List<Map<String, Object>> countUnreadByType(@Param("userId") Long userId);

    @Insert("INSERT INTO notification(user_id, type, title, content, related_id, is_read, create_time) " +
            "VALUES(#{userId}, #{type}, #{title}, #{content}, #{relatedId}, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Notification notification);

    @Update("UPDATE notification SET is_read = 1 WHERE id = #{id}")
    int markAsRead(@Param("id") Long id);

    @Update("UPDATE notification SET is_read = 1 WHERE user_id = #{userId}")
    int markAllAsRead(@Param("userId") Long userId);

    @Delete("DELETE FROM notification WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
