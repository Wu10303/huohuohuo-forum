-- 初始化数据库 schema（请在 JDBC URL 中已指定库名 huohuohuo_forum，此处不再 CREATE/USE，避免 Flyway 连接下无权限或双库问题）

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
  `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
  `password` VARCHAR(100) NOT NULL COMMENT '密码(加密后)',
  `nickname` VARCHAR(50) COMMENT '昵称',
  `avatar` VARCHAR(255) COMMENT '头像URL',
  `email` VARCHAR(100) UNIQUE COMMENT '邮箱',
  `phone` VARCHAR(20) COMMENT '手机号',
  `role` TINYINT DEFAULT 3 COMMENT '角色(1:管理员 2:版主 3:普通用户 4:封禁)',
  `points` INT DEFAULT 0 COMMENT '积分',
  `status` TINYINT DEFAULT 1 COMMENT '状态(0:禁用, 1:正常)',
  `salt` VARCHAR(20) COMMENT '密码盐值',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB COMMENT='用户表';

-- 2. 论坛分区表 (游戏区、美食区、音乐区等)
CREATE TABLE IF NOT EXISTS `forum_category` (
  `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
  `name` VARCHAR(50) NOT NULL UNIQUE COMMENT '分区名称(如:游戏区)',
  `description` VARCHAR(255) COMMENT '分区简介',
  `sort_order` INT DEFAULT 0 COMMENT '排序权重(越大越靠前)',
  `status` TINYINT DEFAULT 1 COMMENT '状态(0:隐藏, 1:显示)',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB COMMENT='论坛分区表';

-- 3. 帖子表
CREATE TABLE IF NOT EXISTS `forum_post` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '帖子ID',
  `category_id` INT NOT NULL COMMENT '所属分区ID',
  `user_id` BIGINT NOT NULL COMMENT '发帖人ID',
  `title` VARCHAR(200) NOT NULL COMMENT '帖子标题',
  `content` TEXT NOT NULL COMMENT '帖子正文(支持富文本/Markdown)',
  `view_count` INT DEFAULT 0 COMMENT '浏览量',
  `reply_count` INT DEFAULT 0 COMMENT '回复数',
  `like_count` INT DEFAULT 0 COMMENT '点赞数',
  `collect_count` INT DEFAULT 0 COMMENT '收藏数',
  `share_count` INT DEFAULT 0 COMMENT '分享数',
  `post_type` VARCHAR(20) COMMENT '帖子类型(如:视频/图集/图文)',
  `xhs_post_id` VARCHAR(100) COMMENT '小红书原贴ID',
  `xhs_post_url` VARCHAR(500) COMMENT '小红书原贴URL',
  `author_nickname` VARCHAR(100) COMMENT '原作者昵称',
  `author_avatar` VARCHAR(500) COMMENT '原作者头像',
  `video_cover_url` VARCHAR(500) COMMENT '视频封面URL',
  `video_url` VARCHAR(500) COMMENT '视频URL',
  `image_urls` TEXT COMMENT '图片URL列表(JSON)',
  `tags` VARCHAR(500) COMMENT '标签(JSON或逗号分隔)',
  `ip_location` VARCHAR(50) COMMENT 'IP归属地',
  `is_top` TINYINT DEFAULT 0 COMMENT '是否置顶(0:否, 1:是)',
  `status` TINYINT DEFAULT 1 COMMENT '状态(0:删除, 1:正常)',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '发帖时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
  INDEX `idx_category` (`category_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='帖子表';

-- 4. 评论表
CREATE TABLE IF NOT EXISTS `forum_comment` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '评论ID',
  `post_id` BIGINT NOT NULL COMMENT '所属帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '评论者ID',
  `parent_id` BIGINT DEFAULT 0 COMMENT '父评论ID（楼层回复）',
  `reply_to_user_id` BIGINT DEFAULT 0 COMMENT '回复的目标用户ID',
  `content` TEXT NOT NULL COMMENT '评论内容',
  `like_count` INT DEFAULT 0 COMMENT '点赞数',
  `status` TINYINT DEFAULT 1 COMMENT '状态(0:删除, 1:正常)',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  INDEX `idx_post` (`post_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='评论表';

-- 5. 帖子点赞表
CREATE TABLE IF NOT EXISTS `post_like` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='帖子点赞表';

-- 6. 收藏表
CREATE TABLE IF NOT EXISTS `favorite` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `post_id` BIGINT NOT NULL COMMENT '帖子ID',
  `user_id` BIGINT NOT NULL COMMENT '收藏用户ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB COMMENT='收藏表';

-- 7. 关注表
CREATE TABLE IF NOT EXISTS `follow` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `follower_id` BIGINT NOT NULL COMMENT '关注者ID',
  `followee_id` BIGINT NOT NULL COMMENT '被关注者ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '关注时间',
  UNIQUE KEY `uk_follower_followee` (`follower_id`, `followee_id`),
  INDEX `idx_followee` (`followee_id`)
) ENGINE=InnoDB COMMENT='关注表';

-- 8. 消息通知表
CREATE TABLE IF NOT EXISTS `notification` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id` BIGINT NOT NULL COMMENT '接收者ID',
  `type` TINYINT NOT NULL COMMENT '类型(1:系统通知 2:评论通知 3:@通知 4:点赞通知 5:关注通知)',
  `title` VARCHAR(200) NOT NULL COMMENT '标题',
  `content` TEXT COMMENT '内容',
  `related_id` BIGINT DEFAULT 0 COMMENT '关联ID(帖子ID、评论ID等)',
  `is_read` TINYINT DEFAULT 0 COMMENT '是否已读(0:未读 1:已读)',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX `idx_user` (`user_id`),
  INDEX `idx_read` (`is_read`)
) ENGINE=InnoDB COMMENT='消息通知表';

-- 插入默认分区数据
INSERT IGNORE INTO `forum_category` (`id`, `name`, `description`, `sort_order`) VALUES 
(1, '游戏区', '探讨各类单机与网游大作', 100),
(2, '美食区', '分享天南海北的美食与菜谱', 90),
(3, '音乐区', '聆听天籁之音，交流音乐心得', 80);

-- 保证帖子引用的 user_id=1 存在（与 init-database 中 admin 一致占位）
INSERT IGNORE INTO `sys_user` (`id`, `username`, `password`, `nickname`, `avatar`, `email`, `phone`, `role`, `points`, `status`, `salt`, `create_time`, `update_time`) VALUES
(1, 'admin', '0192023a7bbd73250516f069df18b500', '管理员', '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png', NULL, NULL, 1, 1000, 1, 'admin', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 插入小红书初始数据
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '喝茶再也不怕睡不着啦💫晚上想喝茶就选熟普', '#喝茶日常[话题]# #在家更爱喝茶[话题]# #初一爱喝茶[话题]# #普洱熟茶[话题]# #泡一壶好茶召唤茶友[话题]# #在家泡一壶好茶[话题]# #初一的沉浸式体验馆[话题]# #初一爱喝茶[话题]# @薯队长 @家居薯 @视频薯', 0, 34, 92, 18, 9, '视频', '695fa4d4000000000e00c832', 'https://www.xiaohongshu.com/explore/695fa4d4000000000e00c832?xsec_token=ABZFMR4ZYSD9n_EttbLnGss4Hs686y9_zVHZQI7yvjrdA%3D&xsec_source=pc_user', '是初一', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo313o9mkfp1o005n343dl4nut3quhpobo', 'http://sns-webpic-qc.xhscdn.com/202604030430/637ca15fa3c8fd701d407c0841db3fd4/1040g2sg31r32pi1800e05n343dl4nut3edschv8!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/637ca15fa3c8fd701d407c0841db3fd4/1040g2sg31r32pi1800e05n343dl4nut3edschv8!nd_dft_wlteh_webp_3'']', '[''喝茶日常'', ''在家更爱喝茶'', ''初一爱喝茶'', ''普洱熟茶'', ''泡一壶好茶召唤茶友'', ''在家泡一壶好茶'', ''初一的沉浸式体验馆'']', '未知', '2026-01-08 20:36:36');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '初一教你泡岩茶❗️5秒出汤喝出岩骨花香✨', '#喝茶日常[话题]# #在家更爱喝茶[话题]# #初一爱喝茶[话题]# #茶叶冲泡方式[话题]# #泡一壶好茶召唤茶友[话题]# #泡茶[话题]# #初一的沉浸式体验馆[话题]# #岩茶[话题]# #茶溜子泡茶[话题]# #岩茶盖碗[话题]#', 0, 8, 57, 16, 4, '视频', '69626f6e000000001a01fbfd', 'https://www.xiaohongshu.com/explore/69626f6e000000001a01fbfd?xsec_token=ABKm6EJDhElU1YHTAZeVS5fsGz6HA0F1IAc7CAgGPahLU%3D&xsec_source=pc_user', '是初一', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo313o9mkfp1o005n343dl4nut3quhpobo', 'http://sns-webpic-qc.xhscdn.com/202604030430/65c844eb0f97161469448110703ae3dd/1040g2sg31r5q7llg7g005n343dl4nut3fuml8l0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/65c844eb0f97161469448110703ae3dd/1040g2sg31r5q7llg7g005n343dl4nut3fuml8l0!nd_dft_wlteh_webp_3'']', '[''喝茶日常'', ''在家更爱喝茶'', ''初一爱喝茶'', ''茶叶冲泡方式'', ''泡一壶好茶召唤茶友'', ''泡茶'', ''初一的沉浸式体验馆'', ''岩茶'', ''茶溜子泡茶'', ''岩茶盖碗'']', '未知', '2026-01-10 23:25:34');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '不得不说这盖碗是真的很省茶叶❗️❗️❗️', '哈哈哈哈视频结尾还有彩蛋
因为结尾那一段实在不知道放哪儿了', 0, 1, 25, 2, 0, '视频', '6964d0fe000000001a0358fa', 'https://www.xiaohongshu.com/explore/6964d0fe000000001a0358fa?xsec_token=ABVngNYhyPhDUgpDZn6scUKUCawWSZkQecZxH6SCcs-u0%3D&xsec_source=pc_user', '是初一', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo313o9mkfp1o005n343dl4nut3quhpobo', 'http://sns-webpic-qc.xhscdn.com/202604030430/5f8fcf28f3ec37099b9b3124c3905537/1040g2sg31r84o75r7ge05n343dl4nut3svq3nqo!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/5f8fcf28f3ec37099b9b3124c3905537/1040g2sg31r84o75r7ge05n343dl4nut3svq3nqo!nd_dft_wlteh_webp_3'']', '[]', '未知', '2026-01-12 18:46:22');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '无标题', '嘿嘿嘿话唠茶友上线🤓又是5分钟⏰只加速不剪辑长视频，准备好你们今天午饭了吗？
今天还很认真的带麦录制🙉就是长视频剪起来太费劲了，吧啦吧啦费劲巴拉', 0, 14, 33, 1, 1, '视频', '6966837e000000001a031767', 'https://www.xiaohongshu.com/explore/6966837e000000001a031767?xsec_token=ABGZFysn1C-WYLy7SY1trzJqDJSkzkIoQv5vf09EUVCsc%3D&xsec_source=pc_user', '是初一', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo313o9mkfp1o005n343dl4nut3quhpobo', 'http://sns-webpic-qc.xhscdn.com/202604030431/98332bd2628e1b1787c85e27983c215b/1040g00831r9pjgj07o005n343dl4nut3a6560eg!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/98332bd2628e1b1787c85e27983c215b/1040g00831r9pjgj07o005n343dl4nut3a6560eg!nd_dft_wlteh_webp_3'']', '[]', '未知', '2026-01-14 11:38:01');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '也许可能✨喝茶本身就是一件愉悦又轻松的事', '最近喝茶不在专注于拍摄和剪辑，而是随机记录（但是今天用心剪辑了一下）
🤗🤗🤗', 0, 4, 19, 1, 0, '视频', '696a7ece000000001a031a0d', 'https://www.xiaohongshu.com/explore/696a7ece000000001a031a0d?xsec_token=ABWZxFhfVGCHlkwYi1sz8QkIgh9yNGzbo4avy16iOV0wI%3D&xsec_source=pc_user', '是初一', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo313o9mkfp1o005n343dl4nut3quhpobo', 'http://sns-webpic-qc.xhscdn.com/202604030431/559a747cf094e45096e805f2fecf480e/1040g2sg31rdcv7dr7ue05n343dl4nut3uvl74s0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/559a747cf094e45096e805f2fecf480e/1040g2sg31rdcv7dr7ue05n343dl4nut3uvl74s0!nd_dft_wlteh_webp_3'']', '[]', '未知', '2026-01-17 10:16:01');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (3, 1, '西雅图爱酒人士好去处', '来西雅图旅行，不来Woodinville Wine Country真的太可惜了！离市区只要30分钟车程，这里聚集了100多家酒庄，而我这次精挑细选的三家酒庄，绝对是喝过最满意的前三名❤️
    
🍷 No.1 Mark Ryan Winery
关键词：摇滚、力量感、陈年潜力
他们家的“Dead Horse”是一款非常有结构感的波尔多风格混酿，带着黑莓、雪松和摩卡的气息，口感层次丰富，适合现在喝，也适合再陈几年。酒标设计也特别有个性，很有收藏价值。
    
🍷 No.2 Fidelitas Wines
关键词：赤霞珠大师、精准表达、性价比高
如果你喜欢赤霞珠，这家是一定不能错过的！酿酒师Charlie Hoppes是Red Mountain产区的传奇人物，他的Cabernet Sauvignon真的非常“干净利落”，单宁细致，风味集中，完全可以媲美Napa $100+的酒，但价格却更亲民。
    
🍷 No.3 DeLille Cellars
关键词：法式优雅、混酿专家、氛围感拉满
这家是Woodinville的明星酒庄之一，酒体风格偏向法国，尤其擅长勃艮第和波尔多式混酿。我最喜欢他们家的Chaleur Blanc（白波尔多混酿）和D2（波尔多红混酿），简直是喝了会点头的那种👏。室内空间设计感满满，是约会/聚会的好地方。
    
📌小贴士：
•	三家都可以现场品酒（建议提前预约）
•	酒庄距离很近，走路就能串门，非常适合半日/一日游
•	带娃的也友好，室外区域宽敞、阳光好，爸妈品酒、孩子晒太阳刚刚好
#北美生活[话题]# #海外生活[话题]# #品酒爱好者[话题]# #葡萄酒世界[话题]# #一起来聊酒[话题]# #美酒与美食[话题]# #红酒[话题]# #品酒笔记[话题]# #用美酒表达浪漫[话题]#', 0, 1, 26, 53, 33, '图集', '688a9d0a0000000025019df0', 'https://www.xiaohongshu.com/explore/688a9d0a0000000025019df0?xsec_token=ABr-z0hQbXec1mLS7Zcm1RVqDZQ3ZpzL_Bht_w8GWoo_A%3D&xsec_source=pc_user', 'LucyDeng', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo31p6qf2js2c0048ftuoh4bp91sn1vj6o', '', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/4ad17c274c1979ea5d98c7c29e257958/1040g2sg31kj1qnef2a8048ftuoh4bp91kqlfm98!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/386a0d3d89a1015c2af209aad42543e9/1040g2sg31kj1qnef2aa048ftuoh4bp91ntfcctg!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/1dcbda984603d74d266b614ce62411a1/1040g2sg31kj1qnef2a9048ftuoh4bp91foepqeo!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/56c7647630710aa6f4169f0d0363c0c9/1040g2sg31kj1qnef2aag48ftuoh4bp91em6he0o!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/7f0d6a5a7c9ffa0164e9f0bd31169857/1040g2sg31kj1qnef2a9g48ftuoh4bp9150ie22o!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/36756930ae09997185699f99a88b8de9/1040g2sg31kj1qnef2a8g48ftuoh4bp91e4jrjf0!nd_dft_wlteh_webp_3'']', '[''北美生活'', ''海外生活'', ''品酒爱好者'', ''葡萄酒世界'', ''一起来聊酒'', ''美酒与美食'', ''红酒'', ''品酒笔记'', ''用美酒表达浪漫'']', '未知', '2025-07-31 06:30:34');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (3, 1, '🛥️西雅图租船实录', '📍出发地：Bellevue & Medina 附近
👨‍👩‍👧‍👦 10人出行，其中4个是小朋友
📅 时间：2025年7月30日 晚上7:00–9:00
🛥️ 船型：带船长，有遮阳、有音响，适合家庭
📱 平台：GetMyBoat App / 官网预订
💵 价格：$734.5
⸻
🌊 我们的经历：
真的太惊险了！我是在下午5:45才在 GetMyBoat 上最终确定订单，出发时间却是晚上7点整！
中间只留了一个多小时准备时间，居然真的成行了！
和船主 Charlie 沟通非常顺利，他直接发了修改后的订单建议：
✅ 出发时间 7pm，结束时间 9pm
✅ 包船含船长
✅ 适合10人，包括小孩
⸻
🔑 实用租船攻略
✅ 推荐平台
•	GetMyBoat（支持中文界面，体验类似Airbnb）
•	也可以参考：Boatsetter、The Electric Boat Company（适合自驾）
✅ 搜索关键词建议
•	地点：Seattle / Bellevue / Lake Union / Lake Washington
•	人数：根据实际填写，特别注意儿童算一位
•	类型选择：Pontoon、Bowrider、Yacht（带Captain更省心）
✅ 时间越早越好（但也有奇迹）
•	旺季建议提前1～2天预订
•	像我们这样“临时下单”也不是没机会，推荐优先筛选【Instant Book】
✅ 上船地点推荐（Bellevue出发建议）
•	Meydenbauer Bay Marina（离Medina超近）
•	Enatai Beach Park（适合皮划艇、小船）
•	Mercer Island 的 Luther Burbank Park（部分船主愿意来这儿接）
    
💡小贴士：
•	问清是否有儿童救生衣（我们有4个小孩）
•	沟通上船地点，尤其你住在Medina附近可要求就近上船
•	可自带食物饮料（部分船有冰箱、音响）
•	出发前一定要查看天气，记得带外套！
#北美生活[话题]# #海外生活[话题]# #出海[话题]# #游艇出海[话题]# #划船[话题]# #租船出海[话题]# #西雅图[话题]# #旅行[话题]##人类幼崽启蒙计划[话题]# #好陪伴就是陪娃玩[话题]#', 0, 0, 23, 16, 12, '图集', '688ac506000000002501b777', 'https://www.xiaohongshu.com/explore/688ac506000000002501b777?xsec_token=ABr-z0hQbXec1mLS7Zcm1RVhQrlQOiiro3hbhfywMzjOQ%3D&xsec_source=pc_user', 'LucyDeng', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo31p6qf2js2c0048ftuoh4bp91sn1vj6o', '', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/566302a57038a382c24e1331edbc8007/1040g2sg31kj6n6qlk86048ftuoh4bp91crbkssg!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/7fc92ae388e478b862908ba9a28324e0/1040g2sg31kj6n6qlk87048ftuoh4bp91rc3qpqo!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/838225f2fd11d3cbf17d260b59c0f834/1040g2sg31kj97auf487048ftuoh4bp91r6gf338!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/5f7f3b8d53f333360e675156e5232ff5/1040g2sg31kj97auf487g48ftuoh4bp91um5gq38!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/e23507b1877d0bbbe6cda4a8d7b16294/1040g2sg31kj97auf488048ftuoh4bp91j9793m0!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/7938e97a699ad34132613cb2355b367e/1040g2sg31kj97auf488g48ftuoh4bp91kkib130!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/4c14ebca8b7d4932eab392d660bdd7ad/1040g2sg31kjc8media7048ftuoh4bp91tq1fb08!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/27b1d159a12cf70a9f64c9327fb7f5b7/1040g2sg31kjc8media7g48ftuoh4bp91bmb6r98!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/f206c3a45fa8465e7dea29450b1ea332/1040g2sg31kjc8media8048ftuoh4bp91rkp2k98!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/99b783e668e037f3efde15007522c2f2/1040g2sg31kj97auf489048ftuoh4bp915tce68o!nd_dft_wlteh_webp_3'']', '[''北美生活'', ''海外生活'', ''出海'', ''游艇出海'', ''划船'', ''租船出海'', ''西雅图'', ''旅行'', ''人类幼崽启蒙计划'', ''好陪伴就是陪娃玩'']', '未知', '2025-07-31 09:21:11');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (3, 1, '西雅图餐厅推荐', '📍餐厅名：Earls Kitchen + Bar
📍地址：多地有分店，我们是在【贝尔维尤店】吃的
📍推荐理由：适合多人聚餐 / 有酒单 / 有孩子可吃的菜
—
🍴【我们点了这些，真·大人小孩都满意】：
🥑Charred Corn + Avocado Dip
玉米酱配脆片，小朋友当零食吃停不下来～
🍤Garlic Prawns
蒜香奶油大虾 + 面包，味道温和，孩子也爱吃
🍗Hot Wings & Earls Wings
一个辣一个不辣，辣味适合大人，不辣版是蜂蜜味，娃也喜欢
🍔Earls Classic Burger
招牌汉堡大人小孩分着吃，搭配薯条超满足
🍝Truffle Tortellini
黑松露奶油意面，大人小孩都爱！好吃不腻
🍣California Roll
经典加州卷，不是生的，孩子吃也安心
🐟Miso Black Cod
味噌鳕鱼+炒饭+菇，非常惊艳！好吃到舔盘！
—
🍸【大人喝点啥？】
他们家酒单比我想象丰富很多！Happy Hour 还有半价鸡尾酒（推荐Espresso Martini 和 White Sangria），葡萄酒按杯也有不少选择～适合边吃边喝慢慢聊。
👶【带娃建议】：
🔹菜单没有儿童餐，但有很多可以调整/分食的选项
🔹汉堡、炸鱼卷、意面、鳄梨酱、寿司卷都很适合小朋友
🔹服务员很友好，愿意帮你少放辣、分盘上菜
—
🎯总结一句话：Earls 是那种“一个菜单能满足所有人”的万能餐厅，无论是约会、朋友局，还是带娃吃饭，都不会踩雷！
📝如果你也在找【适合聚餐 + 能喝酒 + 孩子也能吃】的好地方，这家真值得收藏！
#西雅图美食[话题]# #聚餐推荐[话题]# #亲子友好餐厅[话题]# #小红书探店[话题]# #耳朵餐厅Earls[话题]# #美式餐厅推荐[话题]# #适合聚餐的餐厅[话题]# #西雅图餐厅推荐[话题]#
    
#活出自己的精彩人生[话题]#', 0, 2, 10, 10, 9, '图集', '688ba6900000000025026d03', 'https://www.xiaohongshu.com/explore/688ba6900000000025026d03?xsec_token=ABLNECLw9tTSH2JJma-NuryBdVt7Ay3YQg3pi0TBVhqKg%3D&xsec_source=pc_user', 'LucyDeng', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo31p6qf2js2c0048ftuoh4bp91sn1vj6o', '', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/20f814e9ccc375f4a867b7081414b69f/1040g00831kk228m1ig0048ftuoh4bp91s59v648!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/041fafdc012211252dec6baec24226fd/1040g00831kk228m1ig2g48ftuoh4bp91ntlo6fg!nd_dft_wgth_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/3271c3abe438ec74f6dce087b33e9d34/1040g00831kk228m1ig0g48ftuoh4bp91jgshudo!nd_dft_wgth_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/86822395ca2c49dd097fb56c79f08004/1040g00831kk228m1ig1g48ftuoh4bp91hlieto0!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/57f143658ad4dea6e3b38c0ae60b685d/1040g00831kk228m1ig2048ftuoh4bp91mpcbbjg!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/7a2d512a9053bae2168432673691a44b/1040g00831kk228m1ig1048ftuoh4bp91auqp4e8!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/137b5d98cbf0edf8f5d2788f9430e15b/1040g00831kk228m1ig3048ftuoh4bp91mi7pm7g!nd_dft_wgth_webp_3'']', '[''西雅图美食'', ''聚餐推荐'', ''亲子友好餐厅'', ''小红书探店'', ''耳朵餐厅Earls'', ''美式餐厅推荐'', ''适合聚餐的餐厅'', ''西雅图餐厅推荐'', ''活出自己的精彩人生'']', '未知', '2025-08-01 01:23:28');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (3, 1, '西雅图Seafair隐藏观赏点', '每年8月的 Seafair 是西雅图的夏日重头戏，最大看点之一就是 ✨Blue Angels（蓝天使）飞行表演队！如果你还没体验过，那一定要至少来一次，亲眼看战机划破天际的瞬间，真的会鸡皮疙瘩掉一地。 🔹 推荐导航目的地：
📍Luther Burbank Park - South Parking Lot
地址：2040 84th Ave SE, Mercer Island, WA 98040
•	沿 Bellevue Way SE 向南走
•	上 I-90 West 往 Seattle 方向
•	下 Mercer Island 出口，沿 84th Ave SE 南下
•	公园南门停车场较大，更靠近主草坪和湖边观景点
⸻
🅿️ 停车建议：
•	优先尝试： 公园南侧主停车场（South Lot）
•	如果停满了，可以尝试：
•	Luther Burbank Park North Lot
•	附近居民区街边停车（注意是否有禁停标志）
⸻
🎯 到公园后这样选位：
•	沿湖边走到视野最开阔的草地（朝向西南）
•	飞机会从湖面向你飞来或掠过，适合拍照+观赏
•	有遮阴的树下位置比较抢手，建议一人先找位、一人停好车
⸻
🧺 到场后记得准备：
•	防晒帽子 + 墨镜
•	饮用水 & 零食
•	相机 or 手机广角镜头
•	给孩子耳罩（尤其F-35B & 蓝天使声音超大）
注：并非最佳观赏场地，适合遛娃野餐顺便看飞行表演，想要更加震撼完整的表演，还得去主场地！
#北美生活[话题]# #海外生活[话题]# #航展[话题]# #航展[话题]# #西雅图[话题]##战斗机[话题]# #飞机拍摄[话题]##人类幼崽启蒙计划[话题]# #好陪伴就是陪娃玩[话题]#', 0, 7, 67, 132, 105, '图集', '688d25dc000000002501ce56', 'https://www.xiaohongshu.com/explore/688d25dc000000002501ce56?xsec_token=ABN06PwZfXSknbCyS2sLi22xchk3dWrKqzdZLSwXX1BaU%3D&xsec_source=pc_user', 'LucyDeng', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo31p6qf2js2c0048ftuoh4bp91sn1vj6o', '', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/5a48765adac9e0ee2ba30ea628f00260/1040g00831klllllc2a0g48ftuoh4bp91i5lf7d8!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/c91ff7c4fe7249001c940868a59add85/1040g00831klllllc2a0048ftuoh4bp91568a84g!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/89ea25b1daedcdf98e8cd54828d0d0fa/1040g2sg31klgutbh2g1048ftuoh4bp916a32598!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/25584f7f646f2b645efbf5fb6735eda7/1040g2sg31klgutbh2g0g48ftuoh4bp91qtri1c0!nd_dft_wlteh_webp_3'', ''http://sns-webpic-qc.xhscdn.com/202604030430/4d940b7ad9a43afe40dff691b9e4cfe2/1040g2sg31klgutbh2g0048ftuoh4bp91dvrrecg!nd_dft_wlteh_webp_3'']', '[''北美生活'', ''海外生活'', ''航展'', ''西雅图'', ''战斗机'', ''飞机拍摄'', ''人类幼崽启蒙计划'', ''好陪伴就是陪娃玩'']', '未知', '2025-08-02 04:38:52');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (3, 1, '今天才知道SSAT我out了！', '今天才知道什么是 SSAT。
今天才知道原来这个考试名额半夜就要抢…
今天才知道申请西雅图的私立学校，居然这么卷…
朋友娃开学四年级，今天抢SSAT名额，发现零点开放的名额，凌晨一点华州已经报满了，最后只能去旧金山考[笑哭R]
于是我上网查了查才知道什么是SSAT：
📌 SSAT是申请Lakeside等顶级私立学校必须要考的入学考试，一年最多考5次。
📌 每年只有少数几个年级可以申请，比如Lakeside只在5年级开放小学入学，一年只收36人！
📌 抢考位就像抢演唱会门票，尤其华州通常凌晨一放出来就全满了…
难怪听说很多人从三年级就开始准备。语言要练，数学要刷题，还要写作文、模拟面试、做家长essay。
根本不是“孩子聪明就行”，更像是“一家人一起参加一场战役”。
🧠 SSAT小学组都考什么？
👉 如果准备申请五年级，对应的是 SSAT Elementary Level，考试内容包括：
•	词汇（Verbal）：选同义词，考孩子的词汇量和英语理解力
•	阅读（Reading）：小短文+选择题，看孩子能不能读懂意思
•	数学（Quantitative）：加减乘除、基础几何、分数应用题
•	写作（Writing Sample）：写一小段话，不计分但会寄给学校看表达逻辑
考试内容看起来不难，但对非母语家庭真的不轻松[笑哭R]
有没有人能分享一下SSAT准备经验或Lakeside申请故事？
没啥非分之想，单纯膜拜一下[偷笑R]
#北美生活[话题]# #海外生活[话题]# #备考SAT[话题]# #西雅图[话题]# #私校[话题]# #卷娃[话题]#', 0, 2, 8, 3, 10, '图集', '688d762100000000250232f5', 'https://www.xiaohongshu.com/explore/688d762100000000250232f5?xsec_token=ABN06PwZfXSknbCyS2sLi221OxTYDRaviBHMURuAGPfag%3D&xsec_source=pc_user', 'LucyDeng', 'https://sns-avatar-qc.xhscdn.com/avatar/1040g2jo31p6qf2js2c0048ftuoh4bp91sn1vj6o', '', '', '[''http://sns-webpic-qc.xhscdn.com/202604030430/afba06c7cbf3ed9f6a3a1aceeccf6bd7/1040g2sg31klqifjp3q7g48ftuoh4bp91nv7tauo!nd_dft_wgth_webp_3'']', '[''北美生活'', ''海外生活'', ''备考SAT'', ''西雅图'', ''私校'', ''卷娃'']', '未知', '2025-08-02 10:21:21');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '四川农村酒席 九大碗', '朋友们，吃席了！我们四川农村酒席 #九大碗[话题]# 你们喜欢吃那道菜呢？ #四川美食[话题]# #农村酒席[话题]# #民间传统美食[话题]#', 0, 23, 222, 52, 17, '视频', '64b616a4000000001a0135dc', 'https://www.xiaohongshu.com/explore/64b616a4000000001a0135dc?xsec_token=ABGdhjVb22oFRrVHahj1JnDJ7PV3BhTel3StBqtV_Ztf0%3D&xsec_source=pc_user', '乡土舒四', 'https://sns-avatar-qc.xhscdn.com/avatar/6459f0f7b2b360267e45a5e8.jpg', 'http://sns-webpic-qc.xhscdn.com/202604030431/81cce52d59f1b6e38ff4093ac7dafe80/1000g0082qm212gejm0005ojl63moccm971qbru0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/81cce52d59f1b6e38ff4093ac7dafe80/1000g0082qm212gejm0005ojl63moccm971qbru0!nd_dft_wlteh_webp_3'']', '[''九大碗'', ''四川美食'', ''农村酒席'', ''民间传统美食'']', '未知', '2023-07-18 12:35:48');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '仙草凉粉', '天气炎热，用新鲜仙草做一些传统手工#仙草凉粉[话题]# 草木灰做碱水，Ｑ弹清爽，你们这样吃过吗？#民间传统美食[话题]# #自制凉粉[话题]# #乡村味道[话题]#', 0, 46, 495, 85, 11, '视频', '64bb460a000000001700f4f0', 'https://www.xiaohongshu.com/explore/64bb460a000000001700f4f0?xsec_token=ABzEv5mBsZXRqGNT-Hs7we2yzYbusrx1t3lRvEB0bXlME%3D&xsec_source=pc_user', '乡土舒四', 'https://sns-avatar-qc.xhscdn.com/avatar/6459f0f7b2b360267e45a5e8.jpg', 'http://sns-webpic-qc.xhscdn.com/202604030431/e17a97602adcf1ee2cb2e2f313c03681/1040g00830mqihdd3kg005ojl63moccm96gsorf0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/e17a97602adcf1ee2cb2e2f313c03681/1040g00830mqihdd3kg005ojl63moccm96gsorf0!nd_dft_wlteh_webp_3'']', '[''仙草凉粉'', ''民间传统美食'', ''自制凉粉'', ''乡村味道'']', '未知', '2023-07-22 10:59:22');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '烤全猪', '朋友抬了一个猪儿来打平伙，弄一个 #烤猪[话题]# 猪杂做一锅连锅汤，这感觉简直就像过年一样 #我的美食日记[话题]#', 0, 29, 580, 150, 90, '视频', '64c20500000000000800c105', 'https://www.xiaohongshu.com/explore/64c20500000000000800c105?xsec_token=ABfbi5875NbVfO9TKf5EUj3e6txEH_j8ujBIoWKhIuXxk%3D&xsec_source=pc_user', '乡土舒四', 'https://sns-avatar-qc.xhscdn.com/avatar/6459f0f7b2b360267e45a5e8.jpg', 'http://sns-webpic-qc.xhscdn.com/202604030431/44cb18473d92e83f197fb86c953a1301/1040g00830n15bbpplc005ojl63moccm9tk3d8t0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/44cb18473d92e83f197fb86c953a1301/1040g00830n15bbpplc005ojl63moccm9tk3d8t0!nd_dft_wlteh_webp_3'']', '[''烤猪'', ''我的美食日记'']', '未知', '2023-07-27 13:47:45');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '霸王别鸡汤', '最近天气变化大，给老妈和闺女做个硬菜 #霸王别鸡[话题]# 汤，汤鲜味美，太巴适了！你们也可以试一试哦#我的美食日记[话题]#', 0, 15, 147, 24, 7, '视频', '64c7976b00000000120196f9', 'https://www.xiaohongshu.com/explore/64c7976b00000000120196f9?xsec_token=AB0dkzn4YN_J3OfW72FCE7ZiZXvjwxYJwVmW6cXsUufGI%3D&xsec_source=pc_user', '乡土舒四', 'https://sns-avatar-qc.xhscdn.com/avatar/6459f0f7b2b360267e45a5e8.jpg', 'http://sns-webpic-qc.xhscdn.com/202604030431/177ebb30011c46ca14a65537e3360442/1040g00830n6jf9pk5e005ojl63moccm9ninaum8!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/177ebb30011c46ca14a65537e3360442/1040g00830n6jf9pk5e005ojl63moccm9ninaum8!nd_dft_wlteh_webp_3'']', '[''霸王别鸡'', ''我的美食日记'']', '未知', '2023-07-31 19:13:48');
INSERT INTO `forum_post` (`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, `xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, `video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES (2, 1, '鸡枞菌炖鸡汤', '今天和闺女实现了鸡枞菌自由，炖的鸡汤真的太鲜了，好喝到根本停不下来#民间传统美食[话题]# #鸡枞菌[话题]# #我的美食日记[话题]#', 0, 58, 655, 115, 112, '视频', '64cf9742000000000800e935', 'https://www.xiaohongshu.com/explore/64cf9742000000000800e935?xsec_token=ABQTk7jtJX6OlyhyGhcSixVteYZDrgQovDzlGl1DgbnCg%3D&xsec_source=pc_user', '乡土舒四', 'https://sns-avatar-qc.xhscdn.com/avatar/6459f0f7b2b360267e45a5e8.jpg', 'http://sns-webpic-qc.xhscdn.com/202604030431/d3106a0671aabf2a7d068dcb4f26a378/1040g00830nedem8t6o005ojl63moccm9flof7j0!nd_dft_wlteh_webp_3', '', '[''http://sns-webpic-qc.xhscdn.com/202604030431/d3106a0671aabf2a7d068dcb4f26a378/1040g00830nedem8t6o005ojl63moccm9flof7j0!nd_dft_wlteh_webp_3'']', '[''民间传统美食'', ''鸡枞菌'', ''我的美食日记'']', '未知', '2023-08-06 20:51:14');
