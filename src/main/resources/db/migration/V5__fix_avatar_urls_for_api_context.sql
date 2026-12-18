-- 应用配置了 server.servlet.context-path=/api，头像需走 /api/images/... 才能命中 Spring classpath 静态目录
-- 开发时由 Vite 将 /api 代理到后端；仅写 /images/... 会指向前端端口且无对应静态文件时易裂图

UPDATE `sys_user` SET `avatar` = REPLACE(`avatar`, '/images/avatar/', '/api/images/avatar/') WHERE `avatar` LIKE '/images/avatar/%';
UPDATE `forum_post` SET `author_avatar` = REPLACE(`author_avatar`, '/images/avatar/', '/api/images/avatar/') WHERE `author_avatar` LIKE '/images/avatar/%';
