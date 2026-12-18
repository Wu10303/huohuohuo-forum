# 火火火论坛系统

基于 Spring Boot 2.7 + Vue 3 的前后端分离兴趣社区，覆盖内容论坛、社交关系与实时消息链路。

## 项目结构

```
huohuohuo-forum/
├── src/main/java/com/huohuohuo/forum/
│   ├── annotation/ aspect/ common/ config/ controller/
│   ├── dto/ entity/ enums/ exception/ interceptor/
│   └── mapper/ service/ util/
├── src/main/resources/
│   ├── application.yml              # 端口、数据源、Flyway、上传配置
│   ├── application-local.yml        # 诊断用：跳过 Flyway
│   ├── db/migration/V1~V9__*.sql    # 唯一的建表与数据变更入口
│   └── static/images/               # 默认头像等静态资源
├── frontend/                       # Vue 3 + Vite 5 单页应用
├── docs/product/                   # PRD / 信息架构 / 数据模型 / 迭代路线图
├── docs/paper/                     # 论文前置部分（摘要、目录）
├── init-database.sql               # 仅创建空数据库
└── start.md                        # 启动速查
```

## 核心功能

1. **用户认证**：注册/登录、JWT 令牌、角色权限（管理员/版主/普通用户）、密码加盐存储。
2. **帖子管理**：发布/编辑/删除、分区列表、详情与浏览量、图集与视频、置顶与加精。
3. **评论回复**：楼层回复、@用户、评论点赞、删除评论。
4. **用户互动**：帖子点赞、收藏、关注、互关好友、积分与等级。
5. **搜索与探索**：综合搜索、推荐流（热度分 + 时间衰减）、最新/最热/精华排序、话题榜。
6. **消息通知**：评论/点赞/收藏/关注/系统通知，分组筛选与未读计数。
7. **会话消息**：好友私信（互关可自由发，非互关在对方回复前限 1 条）、群聊建群/邀请/发言。
8. **文件上传**：图片、头像、视频，按月份分目录存储。
9. **实时推送**：STOMP over WebSocket + SockJS，通知/私信/群聊即时刷新，顶栏未读另有轮询兜底。
10. **后台管理**：数据统计、用户封禁、帖子隐藏/置顶/加精（`@AdminOnly` 切面校验）。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | JDK 21、Spring Boot 2.7.12、Spring MVC、Spring AOP、Spring WebSocket |
| 数据 | MySQL 8.0、MyBatis（全注解 SQL，无 XML）、Flyway 8.5.x |
| 认证 | JWT (jjwt 0.11.5, HS512)、`JwtInterceptor` + `AdminAspect` |
| 实时 | WebSocket + STOMP + SockJS，主题 `/topic/user/{id}/*`、`/topic/group/{id}` |
| 前端 | Vue 3.5、Vite 5、Vue Router 4、Axios、自研 UI 组件 |
| 构建 | Maven 3.8+、Node.js 18+ |

## 数据库设计

主要表：`sys_user`、`forum_category`、`forum_post`、`forum_comment`、`post_like`、`comment_like`、`favorite`、`follow`、`notification`、`dm_session`、`dm_message`、`chat_group`、`chat_group_member`、`chat_group_message`。

> **表结构由 `src/main/resources/db/migration/V1~V9` 定义并由 Flyway 自动执行，不要手工建表。**
> V1 建基础表 + 初始数据，V2 私信/群聊，V3 演示账号与帖子，V4/V5 头像路径修正，
> V6 用户活跃时间，V7 加精字段，V8 评论点赞表，V9 修正内置账号密码。

### 演示数据封面说明

V3 灌入的帖子封面是小红书 CDN 的**带签名临时外链**（`sns-webpic-qc.xhscdn.com`），链接过期后 `http` / `https` / 带 Referer 一律返回 403，直接按库里的 `image_urls` 取图就会显示破图。

项目**不修改数据库**：`frontend/src/config/runtime.js` 的 `resolvePostImageUrl()` 会把这类失效外链映射到本地封面 `frontend/public/images/covers/cover-1~12.png`（由 `npm run icons` 生成，640×260 横版、12 组暖色渐变 + 论坛 logo 品牌卡）。卡片里按 `aspect-ratio: 2.5/1` 显示（手机 2.8/1），是横向小长条而非竖版大图。这些属于前端 public 资源，Vite dev / PWA / Capacitor APK 都能直接读取，离线也可见；`handleImageError()` 提供加载失败兜底。用户自己上传的图片走 `/api/uploads/**`，不受影响。

## API 接口

所有接口前缀为 `/api`（`server.servlet.context-path`），统一返回 `{ "code": 200, "message": "操作成功", "data": ... }`。

| 模块 | 前缀 | 代表性接口 |
|---|---|---|
| 认证 | `/api/auth` | `POST /login`、`POST /register`、`GET /user/{id}` |
| 论坛 | `/api/forum` | `GET /categories`、`GET /posts/explore?sort=&keyword=&page=&size=`、`GET /posts/recent`、`GET /topics/trending`、`GET /category/{id}/posts`、`GET /post/{id}`、`POST /post`、`PUT|DELETE /post/{id}` |
| 首页 | `/api/forum/home` | `GET /mockData`（侧栏统计与榜单，实为数据库实时聚合） |
| 评论 | `/api/comment` | `GET /post/{postId}`、`POST /`、`POST /{id}/like`、`DELETE /{id}` |
| 互动 | `/api/interaction` | `POST /post/{id}/like`、`POST /post/{id}/favorite`、`GET /post/{id}/state`、`POST /user/{id}/follow`、`GET /user/favorites` |
| 用户 | `/api/user` | `GET /me`、`PUT /profile`、`PUT /password`、`GET /{id}/profile|posts|following|followers|friends` |
| 通知 | `/api/notification` | `GET /`、`GET /grouped`、`GET /unread-count`、`PUT /{id}/read`、`PUT /read-all`、`DELETE /{id}` |
| 私信 | `/api/message` | `GET /summary`、`GET /dm/sessions`、`GET /dm/{sid}/messages`、`POST /dm/send` |
| 群聊 | `/api/group` | `POST /create`、`GET /list`、`GET /{id}/messages|members|invite-candidates`、`POST /{id}/join|send|invite-followers` |
| 搜索 | `/api/search` | `GET /?keyword=&type=all|post|user` |
| 上传 | `/api/upload` | `POST /image`、`POST /video`、`POST /avatar` |
| 管理 | `/api/admin` | `GET /dashboard|users|posts`、`PUT /user/{id}/status`、`PUT /post/{id}/status|top|featured` |

完整清单以 `controller/` 目录为准。

## 配置说明

- 后端 `src/main/resources/application.yml`：端口 `8082`、`context-path=/api`、数据源、Flyway、上传限制、MyBatis。
- 前端 `frontend/vite.config.js`：`/api` 代理到 `http://localhost:8082`，`ws: true`。
- **凭据外置**：数据源账号口令读 `DB_USERNAME` / `DB_PASSWORD`，`JwtConfig.SECRET` 读 `JWT_SECRET`（或 `-Dforum.jwt.secret`）。后端启动早期由 `DotenvEnvironmentPostProcessor` 自动加载项目根目录 `.env`（已被 `.gitignore` 忽略，模板见 `.env.example`），**因此 IDEA 直接运行 `ForumApplication.main()` 也能启动**，无需配 Run Configuration；显式环境变量 / `-D` 参数优先。仓库不含任何真实口令，缺失或密钥长度不足会在启动阶段直接报错。
- **JWT**：HS512、7 天有效，无刷新与撤销机制；生产建议缩短有效期并接入黑名单。换密钥后旧 token 失效，重新登录即可。
- **上传**：容器层统一由 `spring.servlet.multipart` 配置（100MB / 120MB），业务层在 `FileUploadController` 限图片 10MB / 视频 100MB / 头像 5MB；不再声明会覆盖 yml 的 `MultipartConfigElement` Bean。
- **Flyway**：`clean-disabled: true`，校验失败不会清库。已执行过的迁移不可修改；若本地 checksum 不一致，手动执行 `mvn flyway:repair`。

## 运行指南

前置条件：MySQL 8 已启动、JDK 21 + Maven、Node.js 18+。

```bash
# 1) 只创建空库（不要执行其它建表 SQL）
mysql -u root -p < init-database.sql

# 2) 凭据：本机已有 .env，后端启动时自动加载，可跳过此步
#    没有 .env 时才需要手工注入（详见 start.md）
# export DB_USERNAME=root
# export DB_PASSWORD='你的MySQL口令'
# export JWT_SECRET="$(openssl rand -hex 48)"   # ≥64 字节

# 3) 启动后端：Flyway 自动执行 V1~V9 建表并灌入演示数据
mvn clean spring-boot:run
# 后端地址：http://localhost:8082/api

# 4) 另开终端启动前端
cd frontend
npm install
npm run dev
# 前端地址：http://localhost:5173
```

打开 `http://localhost:5173`，可用 `http://localhost:5173/api/forum/categories` 验证代理。

> 用 IntelliJ IDEA 开发时可直接运行 `ForumApplication.main()`：项目根目录 `.env` 会被自动加载，无需配置 Run Configuration 环境变量（详见 `start.md`）。
> 后端启动时如果报 `Port 8082 was already in use`，先结束占用进程或改 `server.port`。
> 端口与启动顺序也可参考 `start.md`。

## 默认数据

- 9 个分区：游戏区、美食区、音乐区、读书影音、旅行摄影、运动健康、生活闲聊、宠物植物、手工与兴趣。
- 全新安装会创建 9 个分区、12 个演示账号和初始管理员数据；V10 会禁用仍使用默认密码的 `admin/admin123` 和演示账号。
- 如需初始化管理员，在启动前设置一次性环境变量 `APP_ADMIN_PASSWORD`（大小写字母+数字，8-20 位），账号启用后删除该变量。若管理员已修改过密码，V10 不会锁定该账号。
- 旧 MD5 密码会在用户下次成功登录时自动升级为 BCrypt；新注册和修改密码统一使用 BCrypt。

## 安全特性

- JWT 令牌认证 + 拦截器白名单（匿名可读公开内容，写操作必须登录）；每次鉴权都会检查账号当前状态，封禁后旧令牌立即失效。
- 公开用户响应不包含邮箱、手机号、密码和盐值。
- 上传接口校验文件大小与真实文件签名，不接受仅伪造 MIME 类型的文件。
- 管理员接口由 `@AdminOnly` + AOP 切面查库二次校验；STOMP 订阅校验用户本人与群成员身份。
- 密码使用 BCrypt；旧 MD5 密码在成功登录后自动升级。
- 富文本在前端按白名单净化渲染，后端对危险标签做入库拦截。
- 敏感词过滤：发帖/编辑、评论、私信、群聊消息、昵称、群名称统一打码为 `*`（`util/SensitiveWordFilter`，词库 `src/main/resources/sensitive-words.txt`，改词库后重启生效）。
- MyBatis 全部使用 `#{}` 参数化，无字符串拼接型 SQL 注入。

## 扩展建议

- 引入 Redis 缓存、Elasticsearch 全文检索、邮件/短信验证。
- 帖子标签体系、第三方登录。
- WebSocket 已读回执、离线推送与弱网降级轮询。
- 密码算法升级、数据库口令与 JWT 密钥外置、上传文件扩展名白名单。

## 手机 APP（PWA / Android / iOS）

同一份 Vue 代码支持三种形态，完整说明见 [`docs/mobile-app.md`](docs/mobile-app.md)：

- **PWA**：`frontend/dist/` 已带 manifest、Service Worker 与图标，手机浏览器「添加到主屏幕」即可全屏运行。
- **Android**：`frontend/android/` 是 Capacitor 8 工程（`com.huohuohuo.forum`），需在装有 Android Studio 的机器上出 APK。
- **iOS**：`frontend/ios/` 是 Capacitor 8 工程，需在 Mac + Xcode 上出包。

打包到手机前**必须**设置 `VITE_API_BASE_URL` 指向手机可访问到的后端地址（模板见 `frontend/.env.example`），否则 `/api` 会指向 APP 自身而 404。地址逻辑统一在 `frontend/src/config/runtime.js`。本机已安装 Android SDK（`D:\Android\Sdk`）并成功构建出 `app-debug.apk`；iOS 仍需 Mac + Xcode。完整步骤见 [`docs/mobile-app.md`](docs/mobile-app.md)。

## License

MIT License
