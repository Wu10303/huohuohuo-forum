-- 扩充演示数据：真实网名风格用户、多分区帖子、评论与互关关系

-- 1) 补齐分区（老库可能只有 1-3）
INSERT IGNORE INTO `forum_category` (`id`, `name`, `description`, `sort_order`, `status`) VALUES
(4, '读书影音', '书评、影评、播客与好剧安利', 70, 1),
(5, '旅行摄影', '在路上与镜头里，记录风景与人', 60, 1),
(6, '运动健康', '跑步、健身、作息与身心调节', 50, 1),
(7, '生活闲聊', '日常吐槽、树洞与轻松聊天', 40, 1),
(8, '宠物植物', '毛孩子、多肉与阳台小菜园', 30, 1),
(9, '手工与兴趣', '手账、模型、烘焙与各类爱好', 20, 1);

-- 2) 真实网名风格账号（密码统一 123456，MD5: e10adc3949ba59abbe56e057f20f883e）
INSERT IGNORE INTO `sys_user` (`id`, `username`, `password`, `nickname`, `avatar`, `email`, `role`, `points`, `status`, `salt`) VALUES
(1001, 'chuyi_tea', 'e10adc3949ba59abbe56e057f20f883e', '是初一', '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png', 'chuyi_tea@demo.local', 3, 320, 1, 'demo'),
(1002, 'qingning_latte', 'e10adc3949ba59abbe56e057f20f883e', '青柠拿铁', '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png', 'qingning_latte@demo.local', 3, 180, 1, 'demo'),
(1003, 'shan_ye_afeng', 'e10adc3949ba59abbe56e057f20f883e', '山野阿枫', '/api/images/avatar/Multiavatar-Big%20Brother.png', 'shan_ye_afeng@demo.local', 3, 260, 1, 'demo'),
(1004, 'miaoji_rice', 'e10adc3949ba59abbe56e057f20f883e', '妙吉米饭', '/api/images/avatar/Multiavatar-Bugzilla.png', 'miaoji_rice@demo.local', 3, 140, 1, 'demo'),
(1005, 'xingguang_77', 'e10adc3949ba59abbe56e057f20f883e', '星光七七', '/api/images/avatar/Multiavatar-d4dc967e366e4ebc1c.png', 'xingguang_77@demo.local', 3, 205, 1, 'demo'),
(1006, 'yunyou_xiaojiu', 'e10adc3949ba59abbe56e057f20f883e', '云游小酒', '/api/images/avatar/Multiavatar-Doge%20Lavrinovich.png', 'yunyou_xiaojiu@demo.local', 3, 190, 1, 'demo'),
(1007, 'mumu_walker', 'e10adc3949ba59abbe56e057f20f883e', '木木慢跑', '/api/images/avatar/Multiavatar-ed18f24efe2046dbc0.png', 'mumu_walker@demo.local', 3, 155, 1, 'demo'),
(1008, 'kaikaicat', 'e10adc3949ba59abbe56e057f20f883e', '凯凯和猫', '/api/images/avatar/Multiavatar-f6985007cd31ff4c2c.png', 'kaikaicat@demo.local', 3, 175, 1, 'demo'),
(1009, 'penguin_book', 'e10adc3949ba59abbe56e057f20f883e', '企鹅读片会', '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png', 'penguin_book@demo.local', 3, 165, 1, 'demo'),
(1010, 'wuji_handcraft', 'e10adc3949ba59abbe56e057f20f883e', '无忌手作', '/api/images/avatar/Multiavatar-3037198d3c8fd0cda8.png', 'wuji_handcraft@demo.local', 3, 170, 1, 'demo'),
(1011, 'yezi_sound', 'e10adc3949ba59abbe56e057f20f883e', '椰子声波', '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png', 'yezi_sound@demo.local', 3, 150, 1, 'demo'),
(1012, 'late_night_momo', 'e10adc3949ba59abbe56e057f20f883e', '深夜默默', '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png', 'late_night_momo@demo.local', 3, 145, 1, 'demo');

-- 3) 扩充帖子（覆盖多个分区，ID 固定便于幂等）
INSERT IGNORE INTO `forum_post`
(`id`, `category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, `like_count`, `collect_count`, `share_count`, `post_type`, `author_nickname`, `author_avatar`, `tags`, `ip_location`, `status`, `is_top`, `create_time`, `update_time`)
VALUES
(2001, 2, 1001, '今天试了熟普冷泡，居然顺口到离谱', '午后 3 点泡了一壶，晚上加冰块继续喝，完全不苦。有没有同好一起交流口粮茶？', 186, 0, 42, 11, 3, '图文', '是初一', '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png', '["喝茶","熟普","冷泡"]', '杭州', 1, 0, '2026-04-01 20:10:00', NOW()),
(2002, 2, 1004, '空气炸锅烤鸡翅，外脆里嫩的关键是这一步', '腌制至少 4 小时，最后 2 分钟刷一层蜂蜜水，颜色和口感会惊喜。', 233, 0, 58, 19, 8, '图文', '妙吉米饭', '/api/images/avatar/Multiavatar-Bugzilla.png', '["美食","家常菜"]', '成都', 1, 0, '2026-04-02 12:22:00', NOW()),
(2003, 1, 1005, '四排上分心得：沟通节奏比枪法更重要', '我们队从开局就约定指挥和信息格式，容错率明显提高。', 341, 0, 77, 24, 10, '图文', '星光七七', '/api/images/avatar/Multiavatar-d4dc967e366e4ebc1c.png', '["游戏","上分"]', '上海', 1, 0, '2026-04-02 22:05:00', NOW()),
(2004, 3, 1011, '最近循环最多的 5 首通勤歌单', '偏 chill 的电子和女声，地铁上听很解压。你们也来互换歌单吧。', 198, 0, 36, 15, 5, '图文', '椰子声波', '/api/images/avatar/Multiavatar-39603a86c99f39bfa8.png', '["音乐","歌单"]', '深圳', 1, 0, '2026-04-01 08:16:00', NOW()),
(2005, 4, 1009, '《沙丘2》二刷后，我终于看懂了这段镜头隐喻', '导演把角色抉择和宗教象征压在一个转场里，细节太多了。', 265, 0, 49, 21, 7, '图文', '企鹅读片会', '/api/images/avatar/Multiavatar-087a7cf5ed0fd1acc2.png', '["电影","影评"]', '北京', 1, 0, '2026-03-31 21:35:00', NOW()),
(2006, 5, 1006, '周末短途徒步：不赶路的山谷路线分享', '全程 8km 难度不高，适合新手。记得带防风外套，山里温差大。', 289, 0, 52, 28, 12, '图文', '云游小酒', '/api/images/avatar/Multiavatar-Doge%20Lavrinovich.png', '["旅行","徒步"]', '重庆', 1, 0, '2026-04-02 09:40:00', NOW()),
(2007, 6, 1007, '新手跑步第 30 天：心率稳下来后真的不一样', '一开始只跑 2km，现在可以轻松 5km。核心是慢下来，不要跟别人比配速。', 172, 0, 33, 13, 4, '图文', '木木慢跑', '/api/images/avatar/Multiavatar-ed18f24efe2046dbc0.png', '["运动","跑步"]', '南京', 1, 0, '2026-04-01 06:55:00', NOW()),
(2008, 7, 1012, '深夜树洞：成年人的松弛感到底怎么练出来的', '最近总觉得被工作追着跑，想听听大家怎么做情绪切换。', 312, 0, 61, 26, 9, '图文', '深夜默默', '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png', '["生活","树洞"]', '广州', 1, 0, '2026-04-02 23:18:00', NOW()),
(2009, 8, 1008, '猫咪换粮一周记录：软便终于稳定了', '先 3:7 混粮，再 5:5，最后全量替换，观察食欲和便便状态最重要。', 224, 0, 47, 20, 6, '图文', '凯凯和猫', '/api/images/avatar/Multiavatar-f6985007cd31ff4c2c.png', '["宠物","养猫"]', '苏州', 1, 0, '2026-03-30 19:45:00', NOW()),
(2010, 9, 1010, '第一次做皮具卡包，边油总算不翻车了', '打磨到 600 目再上边油，干了再抛光，成品会细腻很多。', 164, 0, 31, 12, 3, '图文', '无忌手作', '/api/images/avatar/Multiavatar-3037198d3c8fd0cda8.png', '["手作","皮具"]', '西安', 1, 0, '2026-04-01 15:00:00', NOW()),
(2011, 2, 1002, '青柠气泡冷萃，拍照和口感都很夏天', '柠檬片不要浸太久，不然会发苦。杯壁先挂冰，层次更好看。', 208, 0, 44, 17, 6, '图文', '青柠拿铁', '/api/images/avatar/Multiavatar-529e5924ccee1fa858.png', '["饮品","冷萃"]', '厦门', 1, 0, '2026-04-03 10:20:00', NOW()),
(2012, 1, 1003, '主机党客厅布线避坑：这 3 个细节很关键', 'HDMI 线材、路由器位置和散热空间是大头，提前规划能省很多事。', 191, 0, 39, 14, 4, '图文', '山野阿枫', '/api/images/avatar/Multiavatar-Big%20Brother.png', '["游戏","主机"]', '武汉', 1, 0, '2026-04-03 09:05:00', NOW());

-- 4) 评论互动（让首页/详情看起来更真实）
INSERT IGNORE INTO `forum_comment`
(`id`, `post_id`, `user_id`, `parent_id`, `reply_to_user_id`, `content`, `like_count`, `status`, `create_time`, `update_time`)
VALUES
(3001, 2001, 1002, 0, 0, '我也在喝熟普！冷泡这个思路绝了，今晚试试。', 3, 1, '2026-04-01 20:40:00', NOW()),
(3002, 2001, 1005, 0, 0, '初一你这标题太有画面感了哈哈。', 2, 1, '2026-04-01 21:02:00', NOW()),
(3003, 2002, 1001, 0, 0, '收藏了，周末就按这个做。', 1, 1, '2026-04-02 13:16:00', NOW()),
(3004, 2003, 1003, 0, 0, '太认同了，信息报点统一后真的少吵架。', 4, 1, '2026-04-02 22:30:00', NOW()),
(3005, 2003, 1011, 0, 0, '能不能出一期语音沟通模板？', 1, 1, '2026-04-02 22:47:00', NOW()),
(3006, 2004, 1009, 0, 0, '求歌单链接！最近正好想换。', 2, 1, '2026-04-01 09:02:00', NOW()),
(3007, 2005, 1012, 0, 0, '这段我也反复看了三遍，终于懂你说的隐喻。', 2, 1, '2026-03-31 22:15:00', NOW()),
(3008, 2006, 1006, 0, 0, '补充一下：那条路线下雨天会很滑，鞋底要抓地。', 1, 1, '2026-04-02 10:01:00', NOW()),
(3009, 2007, 1007, 0, 0, '慢跑真的是长期主义，别被第一周劝退。', 2, 1, '2026-04-01 07:08:00', NOW()),
(3010, 2008, 1001, 0, 0, '先把睡眠守住，很多焦虑会自然降下来。', 5, 1, '2026-04-02 23:46:00', NOW()),
(3011, 2009, 1008, 0, 0, '换粮期观察表我可以整理一个模板给你们。', 1, 1, '2026-03-30 20:06:00', NOW()),
(3012, 2010, 1010, 0, 0, '边油翻车的人握手！你这方法很实用。', 1, 1, '2026-04-01 15:27:00', NOW()),
(3013, 2011, 1001, 0, 0, '青柠和冷萃太配了，明天安排。', 2, 1, '2026-04-03 10:58:00', NOW()),
(3014, 2012, 1005, 0, 0, '散热这条真的很多人忽略，后期噪音大得离谱。', 1, 1, '2026-04-03 09:33:00', NOW());

-- 5) 互关关系（便于消息/好友链路演示）
INSERT IGNORE INTO `follow` (`follower_id`, `followee_id`, `create_time`) VALUES
(1001, 1002, NOW()),
(1002, 1001, NOW()),
(1001, 1005, NOW()),
(1005, 1001, NOW()),
(1003, 1006, NOW()),
(1006, 1003, NOW()),
(1007, 1012, NOW()),
(1012, 1007, NOW()),
(1008, 1001, NOW()),
(1001, 1008, NOW());

-- 6) 点赞 / 收藏（支撑探索页推荐排序）
INSERT IGNORE INTO `post_like` (`post_id`, `user_id`, `create_time`) VALUES
(2001, 1002, NOW()), (2001, 1005, NOW()), (2001, 1011, NOW()),
(2003, 1001, NOW()), (2003, 1003, NOW()), (2003, 1007, NOW()),
(2008, 1001, NOW()), (2008, 1002, NOW()), (2008, 1009, NOW()),
(2011, 1001, NOW()), (2011, 1006, NOW());

INSERT IGNORE INTO `favorite` (`post_id`, `user_id`, `create_time`) VALUES
(2001, 1002, NOW()), (2002, 1001, NOW()), (2006, 1003, NOW()),
(2008, 1005, NOW()), (2011, 1001, NOW()), (2012, 1006, NOW());

-- 7) 回填帖子计数（与评论/互动一致）
UPDATE `forum_post` p
SET p.reply_count = (
  SELECT COUNT(1) FROM `forum_comment` c WHERE c.post_id = p.id AND c.status = 1
)
WHERE p.id BETWEEN 2001 AND 2012;

UPDATE `forum_post` p
SET p.like_count = (
  SELECT COUNT(1) FROM `post_like` l WHERE l.post_id = p.id
)
WHERE p.id BETWEEN 2001 AND 2012;

UPDATE `forum_post` p
SET p.collect_count = (
  SELECT COUNT(1) FROM `favorite` f WHERE f.post_id = p.id
)
WHERE p.id BETWEEN 2001 AND 2012;
