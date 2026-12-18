ALTER TABLE `forum_post`
ADD COLUMN `is_featured` TINYINT DEFAULT 0 COMMENT '是否精华(0:否, 1:是)' AFTER `is_top`;
