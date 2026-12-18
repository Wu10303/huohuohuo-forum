package com.huohuohuo.forum.mapper;

import com.huohuohuo.forum.entity.Post;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface PostMapper {

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.category_id = #{categoryId} AND p.status = 1 " +
            "ORDER BY p.is_top DESC, p.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Post> listByCategory(@Param("categoryId") Integer categoryId,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 " +
            "ORDER BY p.create_time DESC " +
            "LIMIT #{limit}")
    List<Post> getRecentPosts(@Param("limit") int limit);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.id = #{id}")
    Post findById(@Param("id") Long id);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.user_id = #{userId} AND p.status = 1 " +
            "ORDER BY p.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Post> listByUser(@Param("userId") Long userId,
                          @Param("offset") int offset,
                          @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM forum_post WHERE user_id = #{userId} AND status = 1")
    int countByUser(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM forum_post WHERE user_id = #{userId} AND DATE(create_time) = CURDATE() AND status = 1")
    int countTodayPostsByUserId(@Param("userId") Long userId);

    @Insert("INSERT INTO forum_post(category_id, user_id, title, content, view_count, reply_count, like_count, collect_count, share_count, post_type, xhs_post_id, xhs_post_url, author_nickname, author_avatar, video_cover_url, video_url, image_urls, tags, ip_location, is_top, status, create_time, update_time) " +
            "VALUES(#{categoryId}, #{userId}, #{title}, #{content}, 0, 0, 0, 0, 0, #{postType}, #{xhsPostId}, #{xhsPostUrl}, #{authorNickname}, #{authorAvatar}, #{videoCoverUrl}, #{videoUrl}, #{imageUrls}, #{tags}, #{ipLocation}, 0, 1, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Post post);

    @Update("UPDATE forum_post SET title = #{title}, content = #{content}, update_time = NOW() WHERE id = #{id}")
    int update(Post post);

    @Update("UPDATE forum_post SET status = 0 WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Update("UPDATE forum_post SET status = #{status} WHERE id = #{id}")
    void updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("UPDATE forum_post SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET reply_count = reply_count + 1 WHERE id = #{id}")
    int incrementReplyCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLikeCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET like_count = like_count - 1 WHERE id = #{id}")
    int decrementLikeCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET is_top = #{isTop} WHERE id = #{id}")
    void updateIsTop(@Param("id") Long id, @Param("isTop") Integer isTop);

    @Update("UPDATE forum_post SET is_featured = #{isFeatured} WHERE id = #{id}")
    void updateIsFeatured(@Param("id") Long id, @Param("isFeatured") Integer isFeatured);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 AND " +
            "(p.title LIKE #{keyword} OR p.content LIKE #{keyword}) " +
            "ORDER BY p.is_top DESC, p.create_time DESC LIMIT #{offset}, #{limit}")
    List<Post> searchByKeyword(@Param("keyword") String keyword, @Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 " +
            "AND (#{keyword} = '' OR p.title LIKE #{keywordLike} OR p.content LIKE #{keywordLike}) " +
            "ORDER BY p.is_top DESC, p.create_time DESC LIMIT #{offset}, #{limit}")
    List<Post> listExploreLatest(@Param("keyword") String keyword,
                                 @Param("keywordLike") String keywordLike,
                                 @Param("offset") int offset,
                                 @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM forum_post WHERE status = 1")
    long countPublishedPosts();

    @Select("SELECT content FROM forum_post WHERE status = 1 ORDER BY id DESC LIMIT #{limit}")
    List<String> getRecentPostContents(@Param("limit") int limit);

    @Select("SELECT content FROM forum_post WHERE category_id = #{categoryId} AND status = 1 ORDER BY id DESC LIMIT #{limit}")
    List<String> getRecentPostContentsByCategory(@Param("categoryId") Integer categoryId, @Param("limit") int limit);

    /**
     * 推荐流排序：互动加权分 × 精华加成 × 指数时间衰减（半衰期见 {@code forum.ranking.half-life-hours}）。
     * 公式与权重口径由 RankingProperties 统一维护，这里只负责拼 SQL。
     */
    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 " +
            "AND (#{keyword} = '' OR p.title LIKE #{keywordLike} OR p.content LIKE #{keywordLike}) " +
            "ORDER BY p.is_top DESC, " +
            "(IFNULL(p.like_count,0) * #{likeWeight} " +
            "+ IFNULL(p.reply_count,0) * #{replyWeight} " +
            "+ IFNULL(p.collect_count,0) * #{collectWeight} " +
            "+ IFNULL(p.share_count,0) * #{shareWeight} " +
            "+ IFNULL(p.view_count,0) * #{viewWeight}) " +
            "* (CASE WHEN p.is_featured = 1 THEN #{featuredBoost} ELSE 1 END) " +
            "* EXP(-0.6931471805599453 * TIMESTAMPDIFF(HOUR, p.create_time, NOW()) / #{halfLifeHours}) DESC, " +
            "p.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Post> listExploreRecommend(@Param("keyword") String keyword,
                                    @Param("keywordLike") String keywordLike,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit,
                                    @Param("likeWeight") double likeWeight,
                                    @Param("replyWeight") double replyWeight,
                                    @Param("collectWeight") double collectWeight,
                                    @Param("shareWeight") double shareWeight,
                                    @Param("viewWeight") double viewWeight,
                                    @Param("featuredBoost") double featuredBoost,
                                    @Param("halfLifeHours") double halfLifeHours);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 " +
            "AND (#{keyword} = '' OR p.title LIKE #{keywordLike} OR p.content LIKE #{keywordLike}) " +
            "ORDER BY p.is_top DESC, (ifnull(p.like_count,0) + ifnull(p.reply_count,0) + ifnull(p.view_count,0)) DESC, p.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Post> listExploreHottest(@Param("keyword") String keyword,
                                    @Param("keywordLike") String keywordLike,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit);

    @Select("SELECT p.*, u.points AS author_points FROM forum_post p " +
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.status = 1 AND p.is_featured = 1 " +
            "AND (#{keyword} = '' OR p.title LIKE #{keywordLike} OR p.content LIKE #{keywordLike}) " +
            "ORDER BY p.is_top DESC, p.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Post> listExploreFeatured(@Param("keyword") String keyword,
                                    @Param("keywordLike") String keywordLike,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit);
}
