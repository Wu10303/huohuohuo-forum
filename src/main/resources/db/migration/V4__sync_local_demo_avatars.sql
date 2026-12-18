-- 演示用户 / 图文帖头像改为前端静态资源 images/avatar（INSERT IGNORE 不会重跑 V3 时同步本变更）

UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png' WHERE `id` = 1;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-3037198d3c8fd0cda8.png' WHERE `id` = 2;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png' WHERE `id` = 1001;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png' WHERE `id` = 1002;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-Big%20Brother.png' WHERE `id` = 1003;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-Bugzilla.png' WHERE `id` = 1004;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-d4dc967e366e4ebc1c.png' WHERE `id` = 1005;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-Doge%20Lavrinovich.png' WHERE `id` = 1006;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-ed18f24efe2046dbc0.png' WHERE `id` = 1007;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-f6985007cd31ff4c2c.png' WHERE `id` = 1008;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png' WHERE `id` = 1009;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-3037198d3c8fd0cda8.png' WHERE `id` = 1010;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png' WHERE `id` = 1011;
UPDATE `sys_user` SET `avatar` = '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png' WHERE `id` = 1012;

UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png' WHERE `id` = 2001;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-Bugzilla.png' WHERE `id` = 2002;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-d4dc967e366e4ebc1c.png' WHERE `id` = 2003;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png' WHERE `id` = 2004;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png' WHERE `id` = 2005;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-Doge%20Lavrinovich.png' WHERE `id` = 2006;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-ed18f24efe2046dbc0.png' WHERE `id` = 2007;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png' WHERE `id` = 2008;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-f6985007cd31ff4c2c.png' WHERE `id` = 2009;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-3037198d3c8fd0cda8.png' WHERE `id` = 2010;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png' WHERE `id` = 2011;
UPDATE `forum_post` SET `author_avatar` = '/api/images/avatar/Multiavatar-Big%20Brother.png' WHERE `id` = 2012;
