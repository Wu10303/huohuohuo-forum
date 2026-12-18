-- 修正内置账号密码，使种子数据与 AuthService 的校验方式一致
--
-- 问题：V1 的 admin 存的是「无盐 MD5('admin123')」且 salt='admin'；
--       V3 的演示账号存的是「无盐 MD5('123456')」且 salt='demo'。
--       但 AuthService.encryptPassword() = MD5(明文 || salt)，
--       两者不相等，导致所有内置账号登录时都报「密码错误」。
-- 约束：已执行过的 V1/V3 不能改（Flyway checksum 校验），因此新增本版本修正存量数据。
--       WHERE 中限定旧哈希 + 原 salt，只修正从未改过密码的内置账号，可重复执行（幂等）。

UPDATE `sys_user`
SET `password` = MD5(CONCAT('admin123', `salt`))
WHERE `username` = 'admin'
  AND `salt` = 'admin'
  AND `password` = '0192023a7bbd73250516f069df18b500';

UPDATE `sys_user`
SET `password` = MD5(CONCAT('123456', `salt`))
WHERE `id` BETWEEN 1001 AND 1012
  AND `salt` = 'demo'
  AND `password` = 'e10adc3949ba59abbe56e057f20f883e';
