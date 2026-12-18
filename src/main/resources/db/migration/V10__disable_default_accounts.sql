UPDATE `sys_user`
SET `status` = 0,
    `password` = '!disabled'
WHERE `username` = 'admin'
  AND `salt` = 'admin'
  AND `password` = MD5(CONCAT('admin123', `salt`));

UPDATE `sys_user`
SET `status` = 0
WHERE `id` BETWEEN 1001 AND 1012
  AND `salt` = 'demo';
