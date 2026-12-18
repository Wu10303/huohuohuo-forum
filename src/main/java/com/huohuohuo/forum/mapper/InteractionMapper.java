package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.dto.UserFavoritePostItem;
import com.huohuohuo.forum.entity.Favorite;
import com.huohuohuo.forum.entity.Follow;
import com.huohuohuo.forum.entity.PostLike;
import com.huohuohuo.forum.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface InteractionMapper {

    // 帖子点赞相关
    @Select("SELECT * FROM post_like WHERE post_id = #{postId} AND user_id = #{userId}")
    PostLike findPostLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Insert("INSERT INTO post_like(post_id, user_id, create_time) VALUES(#{postId}, #{userId}, NOW())")
    int insertPostLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Delete("DELETE FROM post_like WHERE post_id = #{postId} AND user_id = #{userId}")
    int deletePostLike(@Param("postId") Long postId, @Param("userId") Long userId);

    // 评论点赞相关
    @Select("SELECT COUNT(*) FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int checkCommentLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Insert("INSERT INTO comment_like(comment_id, user_id, create_time) VALUES(#{commentId}, #{userId}, NOW())")
    int insertCommentLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Delete("DELETE FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int deleteCommentLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    // 收藏相关
    @Select("SELECT * FROM favorite WHERE post_id = #{postId} AND user_id = #{userId}")
    Favorite findFavorite(@Param("postId") Long postId, @Param("userId") Long userId);

    @Insert("INSERT INTO favorite(post_id, user_id, create_time) VALUES(#{postId}, #{userId}, NOW())")
    int insertFavorite(@Param("postId") Long postId, @Param("userId") Long userId);

    @Delete("DELETE FROM favorite WHERE post_id = #{postId} AND user_id = #{userId}")
    int deleteFavorite(@Param("postId") Long postId, @Param("userId") Long userId);

    @Select("SELECT p.id, p.title, p.author_nickname AS authorNickname, " +
            "p.view_count AS viewCount, p.reply_count AS replyCount, f.create_time AS favoritedAt " +
            "FROM favorite f INNER JOIN forum_post p ON f.post_id = p.id " +
            "WHERE f.user_id = #{userId} AND p.status = 1 " +
            "ORDER BY f.create_time DESC LIMIT #{offset}, #{size}")
    List<UserFavoritePostItem> findUserFavoritePosts(@Param("userId") Long userId,
                                                     @Param("offset") int offset,
                                                     @Param("size") int size);

    // 关注相关
    @Select("SELECT * FROM follow WHERE follower_id = #{followerId} AND followee_id = #{followeeId}")
    Follow findFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Insert("INSERT INTO follow(follower_id, followee_id, create_time) VALUES(#{followerId}, #{followeeId}, NOW())")
    int insertFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Delete("DELETE FROM follow WHERE follower_id = #{followerId} AND followee_id = #{followeeId}")
    int deleteFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Select("SELECT COUNT(*) FROM follow WHERE followee_id = #{userId}")
    int countFollowers(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM follow WHERE follower_id = #{userId}")
    int countFollowing(@Param("userId") Long userId);

    @Select("SELECT u.* FROM follow f " +
            "JOIN sys_user u ON u.id = f.followee_id " +
            "WHERE f.follower_id = #{userId} AND u.status = 1 " +
            "ORDER BY f.create_time DESC LIMIT #{offset}, #{size}")
    List<User> listFollowingUsers(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT u.* FROM follow f " +
            "JOIN sys_user u ON u.id = f.follower_id " +
            "WHERE f.followee_id = #{userId} AND u.status = 1 " +
            "ORDER BY f.create_time DESC LIMIT #{offset}, #{size}")
    List<User> listFollowerUsers(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT u.* FROM follow f1 " +
            "JOIN follow f2 ON f1.followee_id = f2.follower_id " +
            "JOIN sys_user u ON u.id = f1.followee_id " +
            "WHERE f1.follower_id = #{userId} AND f2.followee_id = #{userId} AND u.status = 1 " +
            "ORDER BY f1.create_time DESC LIMIT #{offset}, #{size}")
    List<User> listMutualFriends(@Param("userId") Long userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM follow f1 JOIN follow f2 ON f1.followee_id = f2.follower_id " +
            "WHERE f1.follower_id = #{userId} AND f2.followee_id = #{userId}")
    int countMutualFriends(@Param("userId") Long userId);
}
