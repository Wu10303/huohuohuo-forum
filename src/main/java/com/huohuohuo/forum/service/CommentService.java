package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.Comment;
import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.enums.NotificationType;
import com.huohuohuo.forum.mapper.CommentMapper;
import com.huohuohuo.forum.mapper.InteractionMapper;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.util.HtmlSanitizer;
import com.huohuohuo.forum.util.SensitiveWordFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;
    private final InteractionMapper interactionMapper;
    private final NotificationService notificationService;
    private final com.huohuohuo.forum.mapper.UserMapper userMapper;
    private final SensitiveWordFilter sensitiveWordFilter;

    public List<Comment> getCommentsByPostId(Long postId) {
        return commentMapper.findByPostId(postId);
    }

    @Transactional
    public Comment createComment(Long postId, Long userId, String content, Long parentId, Long replyToUserId) {
        HtmlSanitizer.assertSafe(content, "评论内容");
        content = sensitiveWordFilter.mask(content);
        Comment comment = new Comment()
                .setPostId(postId)
                .setUserId(userId)
                .setContent(content)
                .setParentId(parentId)
                .setReplyToUserId(replyToUserId);

        commentMapper.insert(comment);

        // 更新帖子回复数
        postMapper.incrementReplyCount(postId);

        Post post = postMapper.findById(postId);
        
        // 1. 如果是对别人的评论进行回复，通知被回复的人
        if (replyToUserId != null && !replyToUserId.equals(userId)) {
            notificationService.createNotification(
                    replyToUserId,
                    NotificationType.COMMENT,
                    "收到新回复",
                    "有人回复了你的评论",
                    postId
            );
        }
        // 2. 否则，如果是直接评论帖子，且不是自己评论自己的帖子，则通知帖子作者
        else if (post != null && post.getUserId() != null && !post.getUserId().equals(userId)) {
            notificationService.createNotification(
                    post.getUserId(),
                    NotificationType.COMMENT,
                    "收到新评论",
                    "你的帖子收到了新的评论",
                    postId
            );
        }

        // 评论增加2积分（每日上限10次，即20分）
        int todayComments = commentMapper.countTodayCommentsByUserId(userId);
        if (todayComments <= 10) {
            userMapper.addPoints(userId, 2);
        }

        return comment;
    }

    @Transactional
    public boolean toggleLikeComment(Long commentId, Long userId) {
        int count = interactionMapper.checkCommentLike(commentId, userId);
        if (count > 0) {
            interactionMapper.deleteCommentLike(commentId, userId);
            commentMapper.decrementLikeCount(commentId);
            return false; // 取消点赞
        } else {
            interactionMapper.insertCommentLike(commentId, userId);
            commentMapper.incrementLikeCount(commentId);
            
            Comment comment = commentMapper.findById(commentId);
            if (comment != null && comment.getUserId() != null && !comment.getUserId().equals(userId)) {
                notificationService.createNotification(
                        comment.getUserId(),
                        NotificationType.LIKE,
                        "收到新的点赞",
                        "你的评论收到了一个赞",
                        comment.getPostId()
                );
            }
            return true; // 点赞成功
        }
    }

    @Transactional
    public boolean deleteComment(Long commentId, Long userId) {
        Comment comment = commentMapper.findById(commentId);
        if (comment == null || !comment.getUserId().equals(userId)) {
            return false;
        }
        return commentMapper.deleteById(commentId) > 0;
    }
}
