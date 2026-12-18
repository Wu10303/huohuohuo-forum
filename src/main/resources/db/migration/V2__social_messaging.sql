-- 社交消息系统升级

CREATE TABLE IF NOT EXISTS `dm_session` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_a` BIGINT NOT NULL,
  `user_b` BIGINT NOT NULL,
  `last_message` VARCHAR(500) DEFAULT NULL,
  `last_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_user_pair` (`user_a`, `user_b`),
  INDEX `idx_last_time` (`last_time`)
) ENGINE=InnoDB COMMENT='私信会话';

CREATE TABLE IF NOT EXISTS `dm_message` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `session_id` BIGINT NOT NULL,
  `sender_id` BIGINT NOT NULL,
  `receiver_id` BIGINT NOT NULL,
  `content` TEXT NOT NULL,
  `msg_type` VARCHAR(20) DEFAULT 'text',
  `is_read` TINYINT DEFAULT 0,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_session_time` (`session_id`, `create_time`),
  INDEX `idx_receiver_read` (`receiver_id`, `is_read`)
) ENGINE=InnoDB COMMENT='私信消息';

CREATE TABLE IF NOT EXISTS `chat_group` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(100) NOT NULL,
  `owner_id` BIGINT NOT NULL,
  `avatar` VARCHAR(255) DEFAULT NULL,
  `announcement` VARCHAR(500) DEFAULT NULL,
  `status` TINYINT DEFAULT 1,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_owner` (`owner_id`)
) ENGINE=InnoDB COMMENT='群聊';

CREATE TABLE IF NOT EXISTS `chat_group_member` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `group_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `role` TINYINT DEFAULT 3 COMMENT '1群主 2管理员 3成员',
  `last_read_at` DATETIME DEFAULT NULL,
  `join_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_group_user` (`group_id`, `user_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='群成员';

CREATE TABLE IF NOT EXISTS `chat_group_message` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `group_id` BIGINT NOT NULL,
  `sender_id` BIGINT NOT NULL,
  `content` TEXT NOT NULL,
  `msg_type` VARCHAR(20) DEFAULT 'text',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_group_time` (`group_id`, `create_time`)
) ENGINE=InnoDB COMMENT='群消息';
