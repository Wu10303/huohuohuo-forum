-- =====================================================
-- 火火火论坛：仅创建空数据库（唯一的手动建库入口）
-- =====================================================
-- 重要：本脚本【不包含任何建表语句】，也不要再手工往库里导入建表 SQL。
-- 表结构与演示数据统一由 Flyway 在后端启动时执行：
--   src/main/resources/db/migration/V1__init.sql ~ V9__fix_demo_account_passwords.sql
--
-- 为什么不能用旧版脚本建表：旧 schema 与 MyBatis 映射已经不一致，例如
--   dm_session 实际字段是 user_a / user_b / last_message（旧版写的是 user1_id / user2_id / update_time）；
--   dm_message 实际字段是 sender_id / receiver_id / msg_type；
--   chat_group 实际字段是 announcement / status（旧版写的是 notice）；
--   forum_post 还需要 collect_count / share_count / post_type / author_* / is_featured 等列。
-- 用旧 schema 建表会得到「表不存在 / 列不存在」之类的运行时错误。
--
-- 约定：表结构或数据需要变更时，一律新增 V10/V11... 迁移脚本；
--       已执行过的 V1~V9 不可修改（Flyway 会做 checksum 校验，改动会导致启动失败）。
--       配置里 clean-disabled=true，校验失败时不会清库，请手动执行 `mvn flyway:repair`。

CREATE DATABASE IF NOT EXISTS `huohuohuo_forum`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `huohuohuo_forum`;

SELECT '空库已就绪；启动后端后由 Flyway V1~V9 自动建表并写入演示数据' AS Result;
