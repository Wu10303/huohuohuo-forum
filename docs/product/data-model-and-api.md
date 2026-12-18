# 数据模型与 API 草案

## 1. 复用现有表
- `sys_user`
- `forum_post`
- `follow`
- `notification`

## 2. 新增表（建议）

### 2.1 私信会话与消息
- `dm_session`
  - `id`, `user_a`, `user_b`, `last_message`, `last_time`, `created_time`
- `dm_message`
  - `id`, `session_id`, `sender_id`, `receiver_id`, `content`, `msg_type`, `is_read`, `create_time`

### 2.2 群聊
- `chat_group`
  - `id`, `name`, `owner_id`, `avatar`, `announcement`, `status`, `create_time`
- `chat_group_member`
  - `id`, `group_id`, `user_id`, `role`, `mute_until`, `join_time`
- `chat_group_message`
  - `id`, `group_id`, `sender_id`, `content`, `msg_type`, `create_time`

## 3. API 草案

### 3.1 个人中心
- `GET /api/user/{userId}/profile`
- `GET /api/user/{userId}/posts?page=1&size=20`
- `GET /api/user/{userId}/following?page=1&size=20`
- `GET /api/user/{userId}/followers?page=1&size=20`
- `GET /api/user/{userId}/friends?page=1&size=20`

### 3.2 消息中心
- `GET /api/notification/grouped?page=1&size=20&type=all|like|favorite|comment|follow|system`
- `GET /api/message/summary`
- `GET /api/message/dm/sessions`
- `GET /api/message/dm/{sessionId}/messages?page=1&size=30`
- `POST /api/message/dm/send`

### 3.3 群消息
- `POST /api/group/create`
- `POST /api/group/{groupId}/join`
- `GET /api/group/list`
- `GET /api/group/{groupId}/messages?page=1&size=30`
- `POST /api/group/{groupId}/send`

### 3.4 探索
- `GET /api/forum/posts/explore?page=1&size=20&sort=recommend|latest&keyword=`

## 4. 返回结构约定
统一使用：
```json
{ "code": 200, "message": "操作成功", "data": {} }
```

## 5. 鉴权边界
- 个人中心本人页 `me/*`：必须登录。
- 关注、私信、群消息写操作：必须登录。
- 私信发送：校验双方互关关系。
- 群发消息：校验发送者是群成员。
