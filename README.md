# 游戏账号交易平台（微服务版）— game-account-platform-zlf

> **GitHub 仓库**：https://github.com/lotus0583/game-account-platform-zlf

> 项目创建标识：**zlf**　|　实训案例编号：**WEFW-XYES**（《基于微服务的校园二手交易平台设计与实现》实训案例扩展实现）
>
> 本项目在实训案例“校园二手交易平台”的基础上，改造为**游戏账号交易平台**：
> 支持多款游戏（含大区/平台）的账号**出售**与**出租**，卖家可自行挂出账号商品并附带外部展示链接，
> 并扩展了收藏、举报、评价、站内通知、信用分、多实例负载均衡验证等能力。
>
> 另附带一个原生 HTML/CSS/JS 前端「账号图录」，由网关同源托管，覆盖全部业务接口：<http://localhost:8080/>。

## 一、技术栈

| 分类 | 技术选型 |
| --- | --- |
| 开发语言 / 构建 | Java 17 / Maven 3.9 |
| 后端框架 | Spring Boot 3.2.5 |
| 微服务框架 | Spring Cloud 2023.0.1 + Spring Cloud Alibaba 2023.0.1.0 |
| 注册发现 | Nacos 2.3.2（组：`ZLF_GAME_GROUP`） |
| 远程调用 / 负载均衡 | OpenFeign + Spring Cloud LoadBalancer |
| 服务网关 | Spring Cloud Gateway |
| 持久层 | MyBatis 3（XML 映射）+ PageHelper |
| 数据库 | MySQL 8.x（3 个独立逻辑库） |
| 接口文档 | Springdoc OpenAPI + Swagger UI |
| 鉴权 | 自研 JWT 拦截器 + AOP 权限校验（非 Spring Security，属扩展） |
| 测试 | JUnit 5 + Mockito + Spring Boot Test |
| 前端界面 | 原生 HTML + CSS + JavaScript（ES Modules）+ ECharts 5.6.0（本地引入）；无框架、无构建，由网关托管静态资源 |

## 二、模块与端口

| 模块 | 说明 | 端口 | 逻辑数据库 |
| --- | --- | --- | --- |
| `gateway-service-zlf` | 统一网关、请求日志、JWT 校验、聚合 Swagger、托管「账号图录」前端 | 8080 | — |
| `user-service-zlf` | 用户注册登录、信息/角色/状态、信用分 | 8081 | `game_user_zlf` |
| `product-service-zlf` | 游戏分类、游戏信息、账号挂售、审核、收藏、举报 | 8082（第二实例 8092） | `game_product_zlf` |
| `order-service-zlf` | 购买/租赁订单、支付模拟、取消/确认、评价、通知 | 8083 | `game_order_zlf` |
| `gametrade-common-zlf` | 公共模块：统一响应、异常、JWT、AOP 日志、OpenAPI | — | — |

## 三、目录结构

```
game-account-platform-zlf/
├── pom.xml                       # 聚合父工程
├── gametrade-common-zlf/         # 公共模块（zlf）
├── gateway-service-zlf/          # 网关（zlf）：含 src/main/resources/static/ 前端「账号图录」
├── user-service-zlf/             # 用户服务（zlf）
├── product-service-zlf/          # 商品（账号）服务（zlf）
├── order-service-zlf/            # 订单服务（zlf）
├── sql/                          # 建库建表与初始化数据脚本（zlf）
├── scripts/                      # 启动 / 初始化辅助脚本（zlf）
├── .idea/                        # IDEA 运行配置（已适配本机环境）
└── README.md
```

## 四、启动步骤（本机已适配）

1. **初始化数据库**（MySQL 8，账号 `root` / 密码 `root`）：
   ```powershell
   cd E:\springqm\game-account-platform-zlf
   powershell -ExecutionPolicy Bypass -File .\scripts\init-db.ps1
   ```
2. **启动 Nacos**（单机模式）：
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\start-nacos.ps1
   ```
   控制台：<http://localhost:8848/nacos>（默认 nacos/nacos）
3. **启动四个服务**：在 IDEA 中依次运行 `.idea/runConfigurations` 下的
   `ZLF - Nacos`、`ZLF - user-service`、`ZLF - product-service`、`ZLF - order-service`、`ZLF - gateway`。
   或使用脚本一键启动：
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1
   ```
   > 新版脚本会自动停止旧服务（避免 jar 被占用导致 `mvn clean` 报 `Failed to delete ...jar`）、自动拉起未运行的 Nacos、构建并等待 4 个服务端口就绪；只想重启不重新构建可加 `-SkipBuild`。`start-nacos.ps1` 现在后台启动 Nacos，就绪后立即返回，不再占用终端。

4. **访问前端界面**：<http://localhost:8080/>（账号图录；无需构建，随网关启动即可）
5. **访问接口文档**：
   - 网关聚合入口：<http://localhost:8080/swagger-ui.html>
   - 用户服务：<http://localhost:8081/swagger-ui.html>
   - 商品服务：<http://localhost:8082/swagger-ui.html>
   - 订单服务：<http://localhost:8083/swagger-ui.html>

## 五、前端界面「账号图录」

访问 <http://localhost:8080/> 即可使用，无需额外启动或构建（静态资源打包在 `gateway-service-zlf` 内，与接口同源）。

- **页面**：市场（筛选/排序/分页/热度榜）、账号档案（图版/价格/卖家/收藏/举报/下单弹窗）、挂牌与编辑、我的（挂牌/买卖订单/收藏/通知/资料与密码）、订单详情（支付/取消/确认/评价/操作日志）、管理台（待审核/举报处理/用户/游戏与分类/平台数据）。
- **覆盖**：47 个对外接口（7 个 `/internal-zlf/**` 内部接口不暴露给前端）；JWT 登录态、401 自动回登录、角色守卫（管理台仅管理员）。
- **设计 · MONO 黑白版**：全站纯黑白视觉系统（`#f2f2ef` 底、`#0a0a0a` 墨黑、灰阶、细线、无圆角、无暖色/纸质纹理）；黑底巨型 hero + 三列黑框账号卡片 + 硬投影悬停、黑底价格带、反白页脚、黑底登录/注册分屏；状态标签改为黑白印章（实心 / 描边 / 灰阶 / 虚线）；图版为黑底巨型编号 + 灰阶纹样 + 大字游戏名，卖家图片加载失败自动回退；标题使用重字重无衬线，编号/数据用等宽字体。
- **LeiBox 组件（当前 skill）**：按 LeiBox 组件库选型并接入三个 vanilla 原生 DOM 组件（源码在 `assets/js/vendor/leibox/`，保留来源声明 `NOTICE.md`，详见 `docs-zlf/08`）：① `ai-generating` 点阵加载 → 市场列表 / 账号档案 / 路由切换 loading；② `stacked-metadata` 标签叠放展开 → 市场页「一笔交易，五步留痕」五步交易流程（悬停/聚焦展开机制标签）；③ `soft-action-wheel` 柔光环形菜单 → 市场 / 账号档案页右下角「快捷入口」（管理台、市场、站内通知、我的、我的订单、挂牌账号；桌面显示、移动端收起）。适配层在 `assets/js/leibox.js`。
- **文件**：`gateway-service-zlf/src/main/resources/static/`（`index.html` + `assets/css/app.css` + 自有 `assets/js/**` 11 个文件，13 个自有文件约 4064 行；另有 LeiBox 组件源码 4 个 JS 文件约 755 行 + 本地引入的 `assets/js/vendor/echarts.min.js` 5.6.0，Apache-2.0）。
- **数据可视化**：管理台「平台数据」用 ECharts 5.6.0 渲染「各游戏在售账号数量」横向条形图与「订单状态分布」环形图，已改为纯黑白灰阶配色；数据来自商品/订单服务统计接口，浏览器本地渲染、无外部数据源。
- **说明与截图**：`..\docs-zlf\08-前端设计与演示说明-zlf.md`、`..\docs-zlf\frontend-mono-shots-zlf\`（新版黑白截图 31 张）、`..\docs-zlf\report-shots-zlf\`（报告截图集，前端部分已同步为 MONO 版）；`..\docs-zlf\frontend-shots-zlf\` 为旧暖纸版历史存档。课程设计报告已同步为 v1.2.0（73 页，2026-12-16）。

## 六、演示账号（初始化数据）

| 用户名 | 密码 | 角色/说明 |
| --- | --- | --- |
| `admin` | `123456` | 管理员：商品审核、用户状态、统计 |
| `seller01` | `123456` | 普通用户（卖家）：已发布多个游戏账号 |
| `seller02` | `123456` | 普通用户（卖家）：出租类账号 |
| `buyer01` | `123456` | 普通用户（买家） |
| `buyer02` | `123456` | 普通用户（买家） |

## 七、IDEA 运行配置（已随项目提供）

IDEA 打开本项目后，可直接运行 `.idea/runConfigurations` 中的配置：

| 运行配置 | 说明 |
| --- | --- |
| `ZLF - 启动 Nacos (8848 standalone)` | 启动 Nacos（需 `JAVA_HOME`，内部已设置） |
| `ZLF - user-service (8081)` | 用户服务 |
| `ZLF - product-service (8082)` | 商品服务 |
| `ZLF - product-service (8092 第二实例·负载均衡验证)` | 多实例负载均衡验证用 |
| `ZLF - order-service (8083)` | 订单服务 |
| `ZLF - gateway-service (8080)` | 网关 |
| `ZLF - 全部业务服务 (8080-8083)` | 一键启动 4 个业务服务（Compound） |

> 注意：本机 IDEA 为 **Community 2025.2.1**，没有 Spring Boot 运行配置类型，因此使用普通 Application 配置运行各启动类；
> 另外该发行版未内置 Lombok 插件，需安装与 build 252 匹配的 Lombok 插件并在 `Settings → Build → Compiler → Annotation Processors`
> 中开启注解处理（详见 `..\docs-zlf\05-IDEA配置检查与调试报告-zlf.md`）。项目已预置 `.idea` 配置与 `.editorconfig`。

## 八、接口功能验证与测试

- **接口自动化验证脚本**：`scripts/verify-api.ps1`（需先启动 Nacos、4 个服务与商品服务 8092 第二实例）
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\verify-api.ps1
  ```
  脚本将执行 57 项端到端验证（注册登录、发布审核、检索收藏举报、下单支付确认、租赁、取消、评价信用分、
  订单日志、站内通知、统计、权限与内部接口隔离、网关路由、多实例负载均衡），并生成验证记录。
- **提示（IDEA 2025.2 新终端中文重复）**：若在 IDEA 的新终端（`终端引擎 = 2025 重制版`）里运行脚本看到中文每个字显示两遍（如“网网关关”），这是 IDEA 新终端对 CJK 宽字符的已知渲染问题，脚本本身与 ConPTY 原始输出均正常。请到 `设置 → 工具 → 终端 → 终端引擎` 改为 **经典**，关闭旧终端标签后重开再运行；或改用 Windows Terminal / 独立 PowerShell 窗口。详见 `..\docs-zlf\04-环境搭建与运行说明-zlf.md` 常见问题。
- **自动化测试**：`mvn test`（58 个 JUnit 5 用例，覆盖 Service 业务规则、Controller 接口与网关过滤器）。
- **测试结果**：58 项自动化测试 + 57 项端到端验证全部通过，详见
  `..\docs-zlf\06-功能验证与接口测试记录-zlf.md` 与 `..\docs-zlf\07-系统测试报告-zlf.md`。

## 九、文档索引（工作区 `docs-zlf/`）

| 文档 | 说明 |
| --- | --- |
| `00-项目开发规范与接口约定-zlf.md` | 开发规范、接口契约、数据库与状态机约定 |
| `01-Swagger接口文档与功能验证指南-zlf.md` | Swagger 使用说明、55 个接口总览、9 步业务流程验证、TC 记录表 |
| `02-实训成果提交说明-zlf.md` | 成果提交清单与说明 |
| `03-课程设计报告-游戏账号交易平台-zlf.docx` | 课程设计报告（11 章 + 5 附录 + 12 图） |
| `04-环境搭建与运行说明-zlf.md` | 环境、数据库、Nacos、IDEA/命令行启动、多实例验证、FAQ |
| `05-IDEA配置检查与调试报告-zlf.md` | IDEA 配置检查与修复记录 |
| `06-功能验证与接口测试记录-zlf.md/.json` | 57 项端到端验证记录 |
| `07-系统测试报告-zlf.md` | 测试方案、用例与结果分析 |
| `08-前端设计与演示说明-zlf.md` | 前端「账号图录 · MONO 黑白版」设计方向、LeiBox 组件落点（点阵加载 / 交易流程 / 快捷入口）、功能地图、ECharts 单色可视化、自测与截图 |
| `微服务架构系统开发综合实训_学生项目设计报告_张林锋_242154101446.docx` | 按实训模板撰写的正式设计报告（含运行截图与测试记录） |

## 十、三次考核阶段包（工作区 `deliverables-zlf/`）

按实训进度安排（第 3 天 / 第 6 天 / 第 9 天 三次考核）提供三个压缩包，每个包包含考核当日及之前的内容：

| 压缩包 | 对应进度 | 主要内容 |
| --- | --- | --- |
| `阶段一-第3天-需求分析与数据库设计-zlf.zip` | 第 1~3 天 | 需求/架构/数据库设计文档、SQL、项目骨架、初步接口设计 |
| `阶段二-第6天-分层开发与业务功能-zlf.zip` | 第 1~6 天 | 分层开发、用户/商品服务完整、订单基础功能、统一异常与 AOP |
| `阶段三-第9天-微服务集成与测试-zlf.zip` | 第 1~9 天 | Nacos/OpenFeign/负载均衡/Gateway、Swagger 验证、测试材料 |

## 十一、zlf 项目标识说明

为保证项目可溯源，本项目在以下位置添加了创建标识 **zlf** 与案例编号 **WEFW-XYES**：

- Maven 坐标：`groupId=com.zlf.gametrade`，各模块 artifactId 以 `-zlf` 结尾；
- Java 包名：`com.zlf.gametrade.*`，实体类以 `Zlf` 结尾（如 `SysUserZlf`）；
- REST 接口路径：`/api/users-zlf/**`、`/api/accounts-zlf/**`、`/api/orders-zlf/**` 等；
- 数据库名：`game_user_zlf`、`game_product_zlf`、`game_order_zlf`；数据表名均以 `_zlf` 结尾；
- Nacos 服务名 / 分组：`*-zlf` / `ZLF_GAME_GROUP`；
- 配置前缀：`zlf.game.*`；响应头：`X-ZLF-Instance`、`X-ZLF-Case`；
- 表注释、接口文档标题、Swagger 描述、启动横幅、日志等。

详细的接口验证、测试报告、课程设计报告与成果提交清单，见工作区 `docs-zlf/` 目录。
