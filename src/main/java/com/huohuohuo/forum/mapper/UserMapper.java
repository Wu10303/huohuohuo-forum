package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    User findByUsername(@Param("username") String username);

    @Select("SELECT * FROM sys_user WHERE email = #{email}")
    User findByEmail(@Param("email") String email);

    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    User findById(@Param("id") Long id);

    @Select({
            "<script>",
            "SELECT * FROM sys_user WHERE id IN",
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
            "</script>"
    })
    List<User> findByIds(@Param("ids") Collection<Long> ids);

    @Insert("INSERT INTO sys_user(username, password, nickname, avatar, email, phone, role, points, status, salt, create_time, update_time) " +
            "VALUES(#{username}, #{password}, #{nickname}, #{avatar}, #{email}, #{phone}, #{role}, #{points}, #{status}, #{salt}, #{createTime}, #{updateTime})")
    int insert(User user);

    @Select("SELECT * FROM sys_user WHERE status = 1 AND " +
            "(username LIKE #{keyword} OR nickname LIKE #{keyword}) LIMIT 20")
    List<User> searchByKeyword(@Param("keyword") String keyword);

    @org.apache.ibatis.annotations.Update("UPDATE sys_user SET status = #{status} WHERE id = #{id}")
    void updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM sys_user WHERE status = 1")
    int countActiveUsers();

    @Select("SELECT COUNT(*) FROM sys_user WHERE status = 1 AND DATE(create_time) = CURDATE()")
    int countNewUsersToday();

    @Select("SELECT * FROM sys_user WHERE status = 1 ORDER BY IFNULL(points, 0) DESC, id ASC LIMIT #{limit}")
    List<User> listTopByPoints(@Param("limit") int limit);

    @Update("UPDATE sys_user SET last_active_at = NOW() WHERE id = #{userId} AND status = 1")
    int touchLastActive(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM sys_user WHERE status = 1 AND last_active_at IS NOT NULL " +
            "AND last_active_at >= DATE_SUB(NOW(), INTERVAL #{minutes} MINUTE)")
    int countActiveWithinMinutes(@Param("minutes") int minutes);

    @Update("UPDATE sys_user SET nickname = #{nickname}, avatar = #{avatar}, update_time = NOW() WHERE id = #{id}")
    int updateProfile(User user);

    @Update("UPDATE sys_user SET password = #{password}, salt = #{salt}, update_time = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password, @Param("salt") String salt);

    @Update("UPDATE sys_user SET points = IFNULL(points, 0) + #{delta} WHERE id = #{userId}")
    int addPoints(@Param("userId") Long userId, @Param("delta") int delta);
}
