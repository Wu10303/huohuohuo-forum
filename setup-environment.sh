#!/bin/bash

# 论坛项目环境部署脚本
echo "=== 火火火论坛系统环境部署 ==="
echo ""

# 1. 检查Java环境
echo "1. 检查Java环境..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
    echo "   ✓ Java已安装: $JAVA_VERSION"
else
    echo "   ✗ Java未安装，请先安装JDK 21"
    exit 1
fi

# 2. 检查Maven环境
echo "2. 检查Maven环境..."
export PATH=$PATH:~/maven/bin
if command -v mvn &> /dev/null; then
    MVN_VERSION=$(mvn -version | head -n 1)
    echo "   ✓ Maven已安装: $MVN_VERSION"
else
    echo "   ✗ Maven未安装"
    echo "   正在下载Maven..."
    curl -o /tmp/maven.tar.gz https://archive.apache.org/dist/maven/maven-3/3.8.6/binaries/apache-maven-3.8.6-bin.tar.gz
    mkdir -p ~/maven
    tar -xzf /tmp/maven.tar.gz -C ~/maven --strip-components=1
    export PATH=$PATH:~/maven/bin
    echo "   ✓ Maven安装完成"
fi

# 3. 检查MySQL环境
echo "3. 检查MySQL环境..."
if command -v mysql &> /dev/null; then
    MYSQL_VERSION=$(mysql --version)
    echo "   ✓ MySQL已安装: $MYSQL_VERSION"
else
    echo "   ✗ MySQL未安装，请先安装MySQL 8.0"
    exit 1
fi

echo ""
echo "=== 环境检查完成 ==="
echo ""
echo "接下来的步骤："
echo "1. 确保MySQL服务已启动"
echo "2. 创建数据库和用户"
echo "3. 设置环境变量 DB_USERNAME / DB_PASSWORD / JWT_SECRET（见 start.md，仓库不保存口令）"
echo "4. 运行项目: mvn clean spring-boot:run"
echo ""
echo "请按回车继续..."
read
