-- 用户最近活跃时间：用于首页「近期在线」等统计（登录与带 token 的请求会更新，具体见 UserPresenceService）

ALTER TABLE `sys_user`
  ADD COLUMN `last_active_at` DATETIME NULL DEFAULT NULL COMMENT '最后活跃时间' AFTER `update_time`;

CREATE INDEX `idx_user_status_last_active` ON `sys_user` (`status`, `last_active_at`);

UPDATE `sys_user`
SET `last_active_at` = `update_time`
WHERE `last_active_at` IS NULL AND `status` = 1;
