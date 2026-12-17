# Famliy · 家族传承平台

> 去中心化、自主建族式的家族传承平台：注册建族 → 分户管理 → 双层权限族谱 → 家族历史 → 时间轴 → 家史博物馆。

不依赖任何中心化家谱机构，任何用户都能自己建一个家族、生成邀请码，族人凭码申请加入并绑定到族谱中的自己这个人，然后共同维护族谱、家史、老照片与口述史。

## 功能特性

- **自主建族**：任何人可创建家族，拿到 8 位邀请码；族人提交申请 → 管理员审核 → 绑定族谱人物
- **分户管理**：一个家族下可分「长房 / 二房」等分支，每个分户单独设家庭管理员
- **双层权限**：`@FamilyRole` / `@HouseholdRole` 注解在接口层做家族级 + 分户级鉴权，管理页面按角色自动渲染
- **族谱可视化**：AntV G6 树图，支持分户切换、节点头像、点击查看人物详情、字辈表与世代对齐
- **家族历史**：一篇完整家史，成员可提修改提案，管理员审核生效并保留版本
- **家族时间轴**：大事记按年代筛选，成员投稿 → 管理员审核 → 展示
- **家史博物馆**：老照片、家谱扫描、家书、视频、口述史音频（支持 AI 转写）
- **家族事务**：公告、留言墙、通讯录、个人中心（我的投稿 / 申请 / 通知未读数）
- **AI 能力**：人物小传自动生成、家族问答（接入大模型）、音频转写（ASR），可按用户每日限额
- **一套代码两端自适应**：响应式布局，手机与 PC 均可用

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 21 · Spring Boot 3.2 · Spring Security（仅认证）· MyBatis-Plus 3.5 · JWT |
| 前端 | Vue 3 · Vite 5 · TypeScript · Pinia · Vue Router · Element Plus · AntV G6 |
| 数据库 | MySQL 8（表结构脚本见 `backend/src/main/resources/db/migration/`） |
| 文件存储 | 腾讯云 COS（`StorageService` 接口抽象，可扩展 OSS / 本地） |
| 文档 | Knife4j（OpenAPI 3，dev 环境可访问） |
| 部署 | Docker / docker-compose（MySQL + 后端 + Nginx 三容器） |

## 目录结构

```
.
├── backend/                 Spring Boot 后端（Maven，包名 com.family.heritage）
│   └── src/main/
│       ├── java/com/family/heritage/
│       │   ├── controller/  Web 层（仅参数校验与转发）
│       │   ├── service/     业务接口 + service/impl/ 实现
│       │   ├── dao/         数据访问层（MyBatis-Plus BaseMapper）
│       │   ├── entity/      数据库实体（xxxDO）
│       │   ├── dto/ vo/     入参与出参对象
│       │   ├── common/      统一响应体 Result / 错误码
│       │   ├── config/      Security / MyBatis-Plus / Knife4j 配置
│       │   └── security/    JWT 过滤器等认证组件
│       └── resources/
│           ├── application.yml       公共配置
│           ├── application-dev.yml   本地开发（不含任何密钥，全部读环境变量）
│           ├── application-prod.yml  生产（全部读环境变量）
│           └── db/migration/         建表与增量 SQL
├── frontend/                Vue 3 前端（Vite，dev 端口 5173，代理 /api → 8080）
├── deploy/                  服务器部署：docker-compose、Dockerfile、部署与 Jenkins 文档
├── docker-compose.yml       生产编排（MySQL + 后端 + Nginx）
├── 族谱批量导入模板.xlsx     整族数据批量录入模板（10 个工作表）
└── 项目使用说明.md           逐页面的使用手册
```

## 快速开始

### 环境要求

- JDK 21、Maven 3.9+
- Node.js 18+
- MySQL 8
- Redis 可选：未安装时验证码与 token 黑名单自动降级为内存实现（`app.redis-enabled: false`）

### 1. 建库

```sql
CREATE DATABASE family_heritage DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

表结构按 `backend/src/main/resources/db/migration/` 下的 `V1`~`V9` 脚本顺序执行（Flyway 默认关闭，避免历史库状态卡迁移链；新库可自行开启 `spring.flyway.enabled`）。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

默认端口 8080，context-path 为 `/api`；接口文档 http://localhost:8080/api/doc.html 。

默认连接 `localhost:3306/family_heritage`，账号 root/123456，可用环境变量 `DB_USERNAME` / `DB_PASSWORD` 覆盖。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 http://localhost:5173 ，页面内 `/api` 请求由 Vite 代理到后端 8080。

> **开发环境验证码为 mock 模式**：固定填 `123456`，真实发送记录打印在后端日志里。

### 4. 注册与体验

打开 `/register` 用手机号 + 密码 + 验证码注册，登录后即可「创建家族」；也可以在「加入家族」页用邀请码申请加入别人的家族。

## 配置说明（密钥全部走环境变量）

仓库内**不含任何真实凭据**，以下变量按需注入即可：

| 变量 | 说明 | 必填 |
|---|---|---|
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号密码 | 否（默认 root/123456） |
| `JWT_SECRET` | JWT 签名密钥，≥32 字节随机串 | 生产必填 |
| `COS_SECRET_ID` / `COS_SECRET_KEY` | 腾讯云 COS 密钥 | 用 COS 存储时必填 |
| `COS_REGION` / `COS_BUCKET` | 存储桶地域与名称（含 APPID 后缀） | 用 COS 存储时必填 |
| `STORAGE_TYPE` | `cos`（默认）或 `local`；`local` 时文件落 `./uploads` | 否 |
| `AI_LLM_API_KEY` / `AI_LLM_MODEL` | 大模型 Key 与模型名（兼容 OpenAI 协议，默认通义千问 `qwen-flash`） | 用 AI 功能时必填 |
| `AI_ASR_ENABLED` | 是否启用语音转写 | 否 |

密钥缺失时对应功能（文件上传的 COS 通道、AI 能力）不可用，不影响其他模块；本地调试建议直接 `STORAGE_TYPE=local`。

## Docker 部署

```bash
cd deploy
cp .env.example .env      # 按注释填好数据库密码、JWT_SECRET、COS 与 AI Key
docker compose up -d --build
```

三容器：`mysql`（仅绑定 127.0.0.1:3306，不暴露公网）、`backend`（不发布端口，仅内网）、`frontend`（Nginx，80）。

服务器从零上线（域名、HTTPS、防火墙、备份、Jenkins 自动发布）的完整步骤见 [deploy/DEPLOY.md](deploy/DEPLOY.md) 与 [deploy/JENKINS.md](deploy/JENKINS.md)。

## 权限模型

| 角色 | 权限范围 |
|---|---|
| 家族管理员 | 全部模块 + 审核 + 分户 / 成员 / 字辈 / 设置管理 |
| 家庭管理员 | 本分户内的人物与内容管理、审核 |
| 普通成员 | 浏览族谱 / 历史 / 时间轴 / 博物馆，投稿内容、提交修改提案、留言 |

成员提交的内容统一走「投稿 → 管理员审核 → 展示」流程，权限判定在接口层用注解完成，前端仅做入口显隐。

## 开发路线图

- **M0** 骨架：注册登录、JWT、统一响应、建表 ✅
- **M1** 建族 / 加入家族、双层权限、分户管理、族谱 CRUD + G6 树 ✅
- **M2** 时间轴、家族历史（版本）、家史博物馆（多文件 + 三维浏览）✅
- **M3** 公告、留言墙、通讯录、个人中心、通知系统 ✅
- **M4** 生产上线：Docker 编排 + Nginx + Jenkins 自动发布 ✅
- **M5** 小程序端（复用同一套 API）

## 参与贡献

1. Fork 本仓库并新建分支：`git checkout -b feature/xxx`
2. 保持后端分层规范（controller 不含业务逻辑，service 接口与实现分离）
3. 提交前请确认没有把任何密钥、`.env`、数据库 dump 提交上去
4. 提 PR 并说明改动点

## 许可证

[MIT](LICENSE)
