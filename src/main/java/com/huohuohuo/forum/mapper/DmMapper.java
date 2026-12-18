package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.DmMessage;
import com.huohuohuo.forum.entity.DmSession;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface DmMapper {

    @Select("SELECT * FROM dm_session WHERE user_a = #{userA} AND user_b = #{userB}")
    DmSession findSessionByPair(@Param("userA") Long userA, @Param("userB") Long userB);

    @Insert("INSERT INTO dm_session(user_a, user_b, last_message, last_time, create_time) VALUES(#{userA}, #{userB}, #{lastMessage}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSession(DmSession session);

    @Update("UPDATE dm_session SET last_message = #{lastMessage}, last_time = NOW() WHERE id = #{id}")
    int updateSessionTail(@Param("id") Long id, @Param("lastMessage") String lastMessage);

    @Insert("INSERT INTO dm_message(session_id, sender_id, receiver_id, content, msg_type, is_read, create_time) VALUES(#{sessionId}, #{senderId}, #{receiverId}, #{content}, #{msgType}, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMessage(DmMessage message);

    @Select("SELECT * FROM dm_message WHERE session_id = #{sessionId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<DmMessage> listMessages(@Param("sessionId") Long sessionId, @Param("offset") int offset, @Param("size") int size);

    @Update("UPDATE dm_message SET is_read = 1 WHERE session_id = #{sessionId} AND receiver_id = #{receiverId} AND is_read = 0")
    int markSessionRead(@Param("sessionId") Long sessionId, @Param("receiverId") Long receiverId);

    @Select("SELECT COUNT(*) FROM dm_message WHERE receiver_id = #{userId} AND is_read = 0")
    int countUnread(@Param("userId") Long userId);

    @Select("SELECT s.id, " +
            "IF(s.user_a = #{userId}, s.user_b, s.user_a) AS partnerId, " +
            "u.username AS partnerUsername, u.nickname AS partnerNickname, u.avatar AS partnerAvatar, " +
            "s.last_message AS lastMessage, s.last_time AS lastTime, " +
            "(SELECT COUNT(*) FROM dm_message m WHERE m.session_id = s.id AND m.receiver_id = #{userId} AND m.is_read = 0) AS unreadCount, " +
            "EXISTS(SELECT 1 FROM follow f WHERE f.follower_id = #{userId} AND f.followee_id = IF(s.user_a = #{userId}, s.user_b, s.user_a)) AS followingPartner " +
            "FROM dm_session s JOIN sys_user u ON u.id = IF(s.user_a = #{userId}, s.user_b, s.user_a) " +
            "WHERE s.user_a = #{userId} OR s.user_b = #{userId} " +
            "ORDER BY s.last_time DESC LIMIT #{offset}, #{size}")
    List<Map<String, Object>> listSessions(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT * FROM dm_session WHERE id = #{id}")
    DmSession findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM dm_message WHERE session_id = #{sessionId} AND sender_id = #{senderId}")
    int countBySessionAndSender(@Param("sessionId") Long sessionId, @Param("senderId") Long senderId);
}
