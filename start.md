# 火火火论坛启动顺序（Windows / PowerShell）

## 0) 前置条件
- 已安装并启动 MySQL 8
- 已安装 JDK 21 和 Maven
- 已安装 Node.js（建议 18+）

## 1) 启动数据库（确认可连接）
```powershell
mysql -u root -p
```

如需首次建库（仅第一次），执行项目根目录的脚本，或手工执行下面的 SQL。
**注意：只创建空库，不要执行任何建表语句**，表结构由 Flyway 在后端启动时自动创建。
```powershell
mysql -u root -p < init-database.sql
```
```sql
CREATE DATABASE IF NOT EXISTS huohuohuo_forum
DEFAULT CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

## 2) 配置凭据（本机已配好，通常无需操作）
仓库不保存数据库口令与 JWT 密钥。后端启动早期会由 `DotenvEnvironmentPostProcessor`
**自动读取项目根目录的 `.env`**，所以：

- **IntelliJ IDEA 里直接运行 `ForumApplication.main()` 即可**，不用配置 Run Configuration 的环境变量；
- `mvn spring-boot:run`、打成 jar 运行同理；
- 控制台出现 `[dotenv] loaded 3 entries from ...\.env` 表示加载成功。

优先级：**显式环境变量 / `-D` JVM 参数 > `.env`**。`.env` 已被 `.gitignore` 忽略，模板见 `.env.example`。
用**固定**密钥重启，已登录的网页和手机 APP 不会掉线；换密钥后旧 token 全部失效，需重新登录。

若要覆盖 `.env`、或部署环境没有 `.env`，就手工设置（只对当前窗口生效）：

PowerShell：
```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的MySQL口令"
$env:JWT_SECRET = -join ((1..96) | ForEach-Object { '{0:x}' -f (Get-Random -Max 16) })
```
Git Bash / Linux：
```bash
export DB_USERNAME=root
export DB_PASSWORD='你的MySQL口令'
export JWT_SECRET="$(openssl rand -hex 48)"
```
也可把 `.env.example` 复制成 `.env` 并填入真实值，后端会自动读取，无需再手工 export。
`JWT_SECRET` 必须 ≥64 字节（HS512 要求）；缺失时后端在启动阶段就会报「缺少 JWT 密钥」，`DB_PASSWORD` 为空则数据库连接失败。
**更换 JWT_SECRET 后旧 token 会失效，重新登录即可。**

## 3) 启动后端（Spring Boot）
```powershell
cd huohuohuo-forum
mvn clean spring-boot:run
```

后端默认地址（见 `application.yml`）：
- `http://localhost:8082/api`

## 4) 启动前端（Vite）
新开一个 PowerShell 窗口执行：
```powershell
cd huohuohuo-forum\frontend
npm install
npm run dev
```

前端默认地址：
- `http://localhost:5173`

## 5) 验证是否启动成功
- 打开首页：`http://localhost:5173`
- 测试接口（通过前端代理）：`http://localhost:5173/api/forum/categories`
- 登录：`POST http://localhost:8082/api/auth/login`。默认 `admin/admin123` 已被 V10 迁移禁用；需要管理员时，在 `.env` 中临时设置强度合格的 `APP_ADMIN_PASSWORD` 后启动，账号创建成功后删除该项。

## 6) 常见问题
- 启动报「缺少 JWT 密钥」或 `Access denied for user`：环境变量没设或值不对，回到第 2 步。
- 端口占用：修改 `application.yml`（后端）或 `frontend/vite.config.js`（前端）。
- 启动时 Tomcat 绑到了意料之外的端口（例如某些开发环境会注入端口变量并占用它）：显式指定即可
  `mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8082"`；
  `curl` 测试本地接口时加 `--noproxy '*'`，避免被环境里的 HTTP 代理拦截返回 502。
- Flyway 校验失败：已执行过的迁移一律不要改（checksum 会不一致），需要变更就新增迁移脚本；本地库元数据已损坏时执行 `mvn flyway:repair` 手动修复。配置里 `clean-disabled: true`，不会自动清库。
- 管理员无法登录：确认是否仍使用默认密码。V10 会禁用默认口令；在 `.env` 临时配置 `APP_ADMIN_PASSWORD` 后重启，登录成功并删除该配置。
- 注册失败/SQL 异常：先看后端控制台日志，再查看 `docs/log`。

打包命令（注意排除 `.env`，避免把本地凭据打进压缩包）：
```
tar -a -c -f "huohuohuo-forum-code.zip" `
  --exclude="huohuohuo-forum/node_modules" `
  --exclude="huohuohuo-forum/frontend/node_modules" `
  --exclude="huohuohuo-forum/target" `
  --exclude="huohuohuo-forum/frontend/dist" `
  --exclude="huohuohuo-forum/.git" `
  --exclude="huohuohuo-forum/.env" `
  "huohuohuo-forum"
```
