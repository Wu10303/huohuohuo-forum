@echo off
chcp 65001 >nul
echo === 火火火论坛系统环境部署 ===
echo.

REM 1. 检查Java环境
echo 1. 检查Java环境...
where java >nul 2>&1
if %errorlevel% == 0 (
    java -version
    echo    ✓ Java已安装
) else (
    echo    ✗ Java未安装，请先安装JDK 21
    pause
    exit /b 1
)

REM 2. 检查Maven环境
echo 2. 检查Maven环境...
set MAVEN_HOME=%USERPROFILE%\maven
set PATH=%PATH%;%MAVEN_HOME%\bin
where mvn >nul 2>&1
if %errorlevel% == 0 (
    mvn -version ^| findstr "Apache Maven"
    echo    ✓ Maven已安装
) else (
    echo    ✗ Maven未安装或未添加到PATH
    echo    请手动安装Maven或运行: 设置环境变量 MAVEN_HOME=%USERPROFILE%\maven
    pause
    exit /b 1
)

REM 3. 检查MySQL环境
echo 3. 检查MySQL环境...
where mysql >nul 2>&1
if %errorlevel% == 0 (
    mysql --version
    echo    ✓ MySQL已安装
) else (
    echo    ✗ MySQL未安装，请先安装MySQL 8.0
    pause
    exit /b 1
)

echo.
echo === 环境检查完成 ===
echo.
echo 接下来的步骤：
echo 1. 确保MySQL服务已启动
echo 2. 创建数据库和用户
echo 3. 设置环境变量 DB_USERNAME / DB_PASSWORD / JWT_SECRET（见 start.md，仓库不保存口令）
echo 4. 运行项目: mvn clean spring-boot:run
echo.
pause
