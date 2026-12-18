-- 评论点赞表
CREATE TABLE IF NOT EXISTS `comment_like` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `comment_id` BIGINT NOT NULL COMMENT '评论ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  UNIQUE KEY `uk_comment_user` (`comment_id`, `user_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='评论点赞表';
