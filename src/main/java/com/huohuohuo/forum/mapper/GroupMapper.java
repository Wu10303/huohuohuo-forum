package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.ChatGroup;
import com.huohuohuo.forum.entity.ChatGroupMember;
import com.huohuohuo.forum.entity.ChatGroupMessage;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface GroupMapper {

    @Insert("INSERT INTO chat_group(name, owner_id, avatar, announcement, status, create_time) VALUES(#{name}, #{ownerId}, #{avatar}, #{announcement}, 1, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertGroup(ChatGroup group);

    @Select("SELECT * FROM chat_group WHERE id = #{id} AND status = 1")
    ChatGroup findGroup(@Param("id") Long id);

    @Insert("INSERT INTO chat_group_member(group_id, user_id, role, last_read_at, join_time) VALUES(#{groupId}, #{userId}, #{role}, NOW(), NOW())")
    int insertMember(ChatGroupMember member);

    @Select("SELECT * FROM chat_group_member WHERE group_id = #{groupId} AND user_id = #{userId}")
    ChatGroupMember findMember(@Param("groupId") Long groupId, @Param("userId") Long userId);

    @Select("SELECT user_id FROM chat_group_member WHERE group_id = #{groupId}")
    List<Long> listMemberUserIds(@Param("groupId") Long groupId);

    @Insert("INSERT INTO chat_group_message(group_id, sender_id, content, msg_type, create_time) VALUES(#{groupId}, #{senderId}, #{content}, #{msgType}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertGroupMessage(ChatGroupMessage message);

    @Select("SELECT gm.id, gm.group_id AS groupId, gm.sender_id AS senderId, gm.content, gm.msg_type AS msgType, gm.create_time AS createTime, " +
            "u.nickname AS senderNickname, u.username AS senderUsername, u.avatar AS senderAvatar " +
            "FROM chat_group_message gm " +
            "LEFT JOIN sys_user u ON u.id = gm.sender_id " +
            "WHERE gm.group_id = #{groupId} ORDER BY gm.create_time DESC LIMIT #{offset}, #{size}")
    List<ChatGroupMessage> listMessages(@Param("groupId") Long groupId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT u.id, u.username, u.nickname, u.avatar, m.role " +
            "FROM chat_group_member m JOIN sys_user u ON u.id = m.user_id " +
            "WHERE m.group_id = #{groupId} ORDER BY m.role ASC, m.join_time ASC")
    List<Map<String, Object>> listGroupMembers(@Param("groupId") Long groupId);

    @Update("UPDATE chat_group_member SET last_read_at = NOW() WHERE group_id = #{groupId} AND user_id = #{userId}")
    int updateLastRead(@Param("groupId") Long groupId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM chat_group_message gm JOIN chat_group_member m ON m.group_id = gm.group_id AND m.user_id = #{userId} " +
            "WHERE gm.sender_id <> #{userId} AND (m.last_read_at IS NULL OR gm.create_time > m.last_read_at)")
    int countUnread(@Param("userId") Long userId);

    @Select("SELECT g.id, g.name, g.avatar, g.owner_id AS ownerId, g.create_time AS createTime, " +
            "(SELECT COUNT(*) FROM chat_group_member m2 WHERE m2.group_id = g.id) AS memberCount, " +
            "(SELECT gm.content FROM chat_group_message gm WHERE gm.group_id = g.id ORDER BY gm.create_time DESC LIMIT 1) AS lastMessage, " +
            "(SELECT gm.create_time FROM chat_group_message gm WHERE gm.group_id = g.id ORDER BY gm.create_time DESC LIMIT 1) AS lastTime, " +
            "(SELECT COUNT(*) FROM chat_group_message gm JOIN chat_group_member m3 ON m3.group_id = g.id AND m3.user_id = #{userId} " +
            " WHERE gm.group_id = g.id AND gm.sender_id <> #{userId} AND (m3.last_read_at IS NULL OR gm.create_time > m3.last_read_at)) AS unreadCount " +
            "FROM chat_group_member m JOIN chat_group g ON g.id = m.group_id " +
            "WHERE m.user_id = #{userId} AND g.status = 1 ORDER BY IFNULL(lastTime, g.create_time) DESC")
    List<Map<String, Object>> listUserGroups(@Param("userId") Long userId);
}
