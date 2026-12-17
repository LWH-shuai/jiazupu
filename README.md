# Famliy · 家族传承平台

> 去中心化、自主建族式的家族传承平台：注册建族 → 分户管理 → 双层权限族谱 → 家族历史 → 时间轴 → 家史博物馆。

不依赖任何中心化家谱机构，任何用户都能自己建一个家族、生成邀请码，族人凭码申请加入并绑定到族谱中的自己这个人，然后共同维护族谱、家史、老照片与口述史。

## 功能特性

- **自主建族**：任何人可创建家族，拿到 8 位邀请码；族人提交申请 → 管理员审核 → 绑定族谱人物
- **分户管理**：一个家族下可分「长房 / 二房」等分支，每个分户单独设家庭管理员
- **双层权限**：`@FamilyRole` / `@HouseholdRole` 注解在接口层做家族级 + 分户级鉴权，管理页面按角色自动渲染
- **族谱可视化**：不走现成树组件，自建「夫妻连体节点 + 直角总线走线 + 移动端适配」的渲染方案（[见下](#族谱渲染这个项目最花功夫的部分)），支持分户切换、人物档案抽屉、关系称谓浮层、导出长图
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
| 前端 | Vue 3 · Vite 5 · TypeScript · Pinia · Vue Router · Element Plus · AntV X6 + Vue Shape |
| 数据库 | MySQL 8（表结构脚本见 `backend/src/main/resources/db/migration/`） |
| 文件存储 | 腾讯云 COS（`StorageService` 接口抽象，可扩展 OSS / 本地） |
| 文档 | Knife4j（OpenAPI 3，dev 环境可访问） |
| 部署 | Docker / docker-compose（MySQL + 后端 + Nginx 三容器） |

## 族谱渲染：这个项目最花功夫的部分

家谱不是「拿个树组件把数据塞进去」。标准树组件天生做不成三件事：**夫妻应该是一个整体**、**父子之间要走族谱的直角总线（┌─┬─┐）**、**一夫多妻 / 续弦不能把子女拆到不同分支**。所以这块是彻底改造过的：数据建模在 [genealogyLayout.ts](frontend/src/utils/genealogyLayout.ts)，节点渲染在 [CoupleNode.vue](frontend/src/views/family/components/tree/CoupleNode.vue) / [SingleNode.vue](frontend/src/views/family/components/tree/SingleNode.vue)，画布与交互在 [FamilyTree.vue](frontend/src/views/family/FamilyTree.vue)。

### 一、先把「人」建模成「家庭单元」

普通树是「一人一节点」，夫妻之间要额外连一条婚姻边，子女只能挂父或挂母，一夫多妻时必然有一方的子女挂错。这里先把人物关系折叠成家庭单元，再参与布局：

- 只取**存续婚姻**（无离婚日期），按 `正室优先 → id 升序` 选每人的主婚姻
- 双方**互为主婚姻** → 合并成一个 `couple` 节点（`m-{marriageId}`），子女挂在这个「夫妻整体」下面
- 侧室 / 续弦 → 独立的单人节点，用**粉色虚线**婚姻边连到主节点，自成一支
- 子女挂载**优先母节点**（父母不在同一家庭单元时），避免一夫多妻场景下子女被父系规则拆散
- 根节点排序：夫妻节点优先，子树越大的越靠左

### 二、走线：注册专用 router，画出族谱的直角总线

内置 router 出来的是平滑曲线或随机折线，而族谱必须是「父节点底部中心垂直引出 → 同父子女共用一条水平总线 → 垂直下落到子女顶部中心」。所以注册了专用走线路由：

```ts
Graph.registerRouter('family-tree', function (this: any) {
  const { x: sx, y: sy } = this.sourceAnchor // 父节点底部中心
  const { x: tx, y: ty } = this.targetAnchor // 子女节点顶部中心
  const busY = Math.min(sy + 14, ty - 20)    // 固定引出 14px，间距过近时取安全值
  return [
    { x: sx, y: sy },
    { x: sx, y: busY },
    { x: tx, y: busY }, // ②③ 同一父节点的子女共享这条水平线，视觉上连成一根总线
    { x: tx, y: ty },
  ]
})
```

配套自定义边 `family-tree-edge`：终点落一个 3px 的装饰圆点、`connector: rounded(6px)` 柔化拐角、端点用 `connectionPoint: { name: 'anchor' }` 而不是默认的 `boundary`——后者按 DOM 实际边界求交点，亚像素误差会让连线和节点之间出现一个小拐折。

### 三、节点：用 Vue 组件直接渲染，而不是画 SVG

节点是 X6 的 Vue Shape，一个节点就是一个 Vue 组件，样式用 CSS 写、头像用背景图，改起来和普通页面一样：

- **夫妻节点是「双圆连体」**：两个 58px 圆用负 margin 重叠成花生形，DOM 顺序刻意倒置 + `row-reverse`，保证左（夫）圆压住右（妻）圆
- 有头像画头像，没有就取**姓氏首字**兜底 + 性别底色（男米金 / 女粉），楷体
- 节点内**只显示姓名**：生卒、配偶、小传全部收进点击后的档案抽屉——族谱的价值是让人一眼看清结构，不是塞满信息
- 节点锁死不可拖动（`interacting: { nodeMovable: false }`），用户怎么点都不会把排版弄乱

### 四、移动端踩过的坑（这套方案真正的成本在这里）

| 现象 | 根因 | 处理 |
|---|---|---|
| iOS 上拖动画布，节点圆圈「脱离」跑到画布原点 | `foreignObject` 内一旦用了 `z-index` / `position`，WebKit 会拆出独立合成层，不跟随画布变换 | 节点内**禁用 z-index / position**，叠层完全靠 DOM 顺序 |
| 头像错位、残留重影 | `<img>` 是独立替换元素，同样不跟随变换 | 头像统一改用 `background-image` |
| 平移时画面撕裂、残影 | WebKit 的光栅缓存不失效 | pan 时逐帧 `display:none` + 读 `offsetHeight` 强制整层重绘；**只对 WebKit 开启**（安卓 Chrome 逐帧 reflow 会打断手势流，导致整页卡死） |
| 双指缩放没反应 | X6 不派发 pan 事件，捏合不触发缩放 | 自监听双指距离算 scale，围绕两指中点 `zoom`，并 `preventDefault` 防止画布漂移 |
| iPhone 长按误打开人物档案 | 触摸松手后浏览器补发合成 mouse/click，X6 的 click 时序不可控 | **弃用 X6 click**：鼠标走 pointer、触摸走 touch，一有位移即取消，按住 500ms 才判长按 |
| 安卓单击时好时坏 | 手势机制会打断 pointer 事件流 | 触摸判定独立走 touch 事件链，开抽屉后在短窗口内吞掉补发的合成 click |

### 五、布局与交互

- 布局用 `@antv/layout` 的 **dagre**（TB，ranksep 150 / nodesep 120），同辈严格同一水平线居中；没有连线的人物先剔除（否则 dagre 会把它们全堆在原点），主图布局完成后再单独排一行放在底部
- 交互：hover / 长按看「TA 是我什么人」（按称谓算法给出「二叔」「表姑」这类叫法）、单击开档案抽屉、分户切换重绘、导出长图 PNG、滚轮 + 双指缩放平移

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
