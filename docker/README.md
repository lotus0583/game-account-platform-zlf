# 基于微服务的游戏账号交易平台（zlf / WEFW-XYES）
# 容器化部署（拓展任务）说明
#
# 本目录提供 Docker 与 Docker Compose 部署材料。由于本项目按实训要求以
# “本地 IDEA + Nacos + MySQL”方式运行与演示，容器化仅作为拓展成果提供，
# 需要先执行 Maven 打包生成各服务 jar，再构建镜像。
#
# 构建与运行步骤：
#   1. 在项目根目录执行（Windows PowerShell）：
#        $env:JAVA_HOME = "E:\jdk-17.0.16"
#        & "E:\idea\plugins\maven\lib\maven3\bin\mvn.cmd" -DskipTests clean package
#   2. 构建并启动全部容器（含 MySQL 8.0、Nacos 2.3.2、4 个服务）：
#        docker compose -f docker/docker-compose.yml up -d --build
#   3. 访问：
#        网关 Swagger : http://localhost:8080/swagger-ui.html
#        Nacos 控制台 : http://localhost:8848/nacos （nacos/nacos）
#   4. 首次启动需初始化容器内 MySQL（docker/init/ 下脚本会自动执行）：
#        容器入口会把 docker/init/*.sql 挂载到 /docker-entrypoint-initdb.d
#
# 说明：Docker 不属于实训基本任务，若本机未安装 Docker，请直接使用 IDEA 方式运行。
