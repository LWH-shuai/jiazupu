<h1 align="center">Famliy · 家族传承平台</h1>

<p align="center"><b>不依赖任何机构，谁都可以为自己的家族建一座数字祠堂。</b></p>

<p align="center">
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/badge/license-MIT-blue.svg?style=flat-square" /></a>
  <img alt="Java" src="https://img.shields.io/badge/Java-21-orange.svg?style=flat-square" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen.svg?style=flat-square" />
  <img alt="Vue" src="https://img.shields.io/badge/Vue-3-42b883.svg?style=flat-square" />
  <img alt="MySQL" src="https://img.shields.io/badge/MySQL-8-4479A1.svg?style=flat-square" />
  <img alt="PRs" src="https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat-square" />
</p>

<p align="center">
  <a href="#快速开始">快速开始</a> ·
  <a href="#功能一览">功能一览</a> ·
  <a href="#项目亮点">项目亮点</a> ·
  <a href="#部署">部署</a> ·
  <a href="项目使用说明.md">使用手册</a>
</p>

---

## 这是什么

一个**去中心化、自主建族**的家族传承平台。

传统家谱有两个绕不过去的门槛：一是修谱要请谱匠、要凑钱、要有人牵头；二是谱书一旦印出来就固化了，散落各地的族人想补一笔、改一处，几乎没有入口。这个项目把这两件事拆开了——**任何人都能自己创建一个家族，生成邀请码，族人凭码申请加入并绑定到族谱里的「自己」这个人**，然后一起维护族谱、家史、老照片和口述史，所有改动走「投稿 → 管理员审核」的流程，既开放又不失控。

技术上它不是一个玩具 Demo：完整的前后端分离工程（Spring Boot + Vue 3），覆盖认证、双层权限、审核流、文件存储、AI 能力、Docker 部署与自动化发布。

## 它解决什么问题

| 传统家谱的痛点 | 这里的做法 |
|---|---|
| 修谱门槛高，得有人牵头、有人出钱 | 任何成员都能注册并一键建族，邀请码拉人，零成本起步 |
| 谱书印出来就固化，改动无处落笔 | 族谱、家史、时间轴、博物馆全部可在线编辑，改动有版本与审核记录 |
| 一支笔说了算，普通族人只能看 | 双层权限：家族管理员 / 家庭管理员 / 普通成员，投稿审核制 |
| 一夫多妻、续弦、入赘在树状图里画不清 | 自研族谱渲染：夫妻合并为家庭单元、侧室虚线分列、子女挂母优先 |
| 老照片、家书、口述史散在各自手机里 | 家史博物馆统一归档，音频可 AI 转写为文字 |
| 老人写不动人物小传 | 接入大模型，一键生成小传草稿，人工再润色 |

## 功能一览

| 模块 | 能力 |
|---|---|
| **建族与加入** | 创建家族并生成 8 位邀请码；族人提交申请、管理员审核、绑定族谱人物 |
| **族谱树** | 可视化族谱，分户切换、人物档案抽屉、关系称谓（「二叔」「表姑」）、新增/编辑/合并人物、人物回收站、导出长图 |
| **分户与字辈** | 一个家族下分「长房 / 二房」，每户单设家庭管理员；配置字辈表并对齐世代 |
| **家族历史** | 一篇完整家史，成员提交修改提案，管理员审核生效并保留历史版本 |
| **家族时间轴** | 大事记按年代筛选，成员投稿、管理员审核后展示 |
| **家史博物馆** | 老照片、家谱扫描、家书、视频、口述史音频，多文件上传 + 三维浏览 + 音频转写 |
| **家族事务** | 公告（置顶）、留言墙、通讯录、通知中心（未读数） |
| **个人中心** | 我的投稿 / 我的申请 / 通知、修改资料与密码、注销账号 |
| **AI 辅助** | 人物小传生成、家族问答，按用户每日限额；密钥缺失时自动降级，不影响其他功能 |

## 项目亮点

**1. 族谱渲染是自研的，不是套树组件**
标准树组件做不出家谱的三件事：夫妻该是一个整体、父子要走直角总线、一夫多妻不能把子女拆散。这里把「人」先折叠成「家庭单元」再布局，注册了专用走线路由画出 `┌─┬─┐` 的总线，节点用 Vue 组件渲染成连体双圆头像，并专门处理了 iOS Safari `foreignObject` 合成层导致节点脱离、WebKit 光栅残影、安卓手势打断 pointer 流等一堆移动端顽疾。详见 [深挖：族谱渲染的定制实现](#深挖族谱渲染的定制实现)。

**2. 双层权限 + 全员审核制**
`@FamilyRole` / `@HouseholdRole` 注解在接口层完成家族级与分户级鉴权，前端只负责入口显隐。普通成员的每一次投稿、修改提案都要经管理员审核才生效，既让全族参与，又保证内容可信。

**3. 数据模型迁就真实宗族关系**
婚姻有正室 / 侧室 / 续弦 / 入赘，子女可能过继、可能同名、可能上一代已作为下一代出现。建模时用「婚姻表 + 人物父母关联」，树形结构由前端按主婚姻规则折叠，所以同一份数据既能画全族总谱，也能按分户只看一支。

**4. 一套代码手机 + PC**
响应式布局，没有单独的小程序/App 版本；手势、抽屉、表单都针对触摸屏做过适配。

**5. 开箱即部署**
三容器 docker-compose（MySQL + 后端 + Nginx），数据库只绑回环地址；配套 Jenkins 流水线做「原子切换 + 秒级回滚」的无感发布，上线流程写在 [deploy/DEPLOY.md](deploy/DEPLOY.md) 和 [deploy/JENKINS.md](deploy/JENKINS.md)。

## 架构

```
┌──────────────┐     HTTPS      ┌──────────────┐    内网     ┌──────────────────┐
│  浏览器 / 手机 │ ─────────────▶ │ Nginx（前端） │ ─────────▶ │ Spring Boot 后端  │
│  Vue 3 + X6   │                │ 静态资源 + 反代│            │ 8080，context /api│
└──────────────┘                └──────────────┘            └────────┬─────────┘
                                                                     │
                                      ┌──────────────────────────────┼───────────────────┐
                                      ▼                              ▼                   ▼
                                ┌──────────┐                 ┌──────────────┐    ┌──────────────┐
                                │ MySQL 8  │                 │ 对象存储 COS  │    │ 大模型 / ASR  │
                                │ 业务数据  │                 │ 图片·音视频   │    │ 小传·问答·转写 │
                                └──────────┘                 └──────────────┘    └──────────────┘
```

后端按阿里巴巴 Java 开发手册分层：`controller` 只做参数校验与转发，`service` 接口与实现分离，`dao` 基于 MyBatis-Plus，出入参分别是 `dto` / `vo`，统一响应体 `Result`，业务异常由全局处理器兜底。文件存储抽象为 `StorageService` 接口，COS / OSS / 本地三种实现随配置切换。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 21 · Spring Boot 3.2 · Spring Security（仅认证）· MyBatis-Plus 3.5 · JWT · Knife4j |
| 前端 | Vue 3 · Vite 5 · TypeScript · Pinia · Vue Router · Element Plus · AntV X6 + Vue Shape |
| 数据库 | MySQL 8（建表脚本见 `backend/src/main/resources/db/migration/`） |
| 文件存储 | 腾讯云 COS（`StorageService` 抽象，可切 OSS / 本地） |
| 部署 | Docker · docker-compose · Nginx · Jenkins |

## 快速开始

**环境**：JDK 21、Maven 3.9+、Node 18+、MySQL 8（Redis 可选，未装时验证码与 token 黑名单自动降级为内存实现）

```bash
# 1. 建库
#    CREATE DATABASE family_heritage DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
#    再按 backend/src/main/resources/db/migration/ 下 V1~V9 顺序执行建表脚本

# 2. 后端（端口 8080，context-path /api）
cd backend
mvn spring-boot:run

# 3. 前端（端口 5173，代理 /api → 8080）
cd frontend
npm install
npm run dev
```

打开 http://localhost:5173 注册即可体验。默认连接 `localhost:3306/family_heritage`（root/123456），可用 `DB_USERNAME` / `DB_PASSWORD` 覆盖。

- 接口文档：http://localhost:8080/api/doc.html
- **开发环境验证码是 mock 模式**：固定填 `123456`
- 不想配 COS：设 `STORAGE_TYPE=local`，文件落到 `./uploads`

## 配置

仓库内**不含任何真实凭据**，全部走环境变量：

| 变量 | 说明 | 必填 |
|---|---|---|
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号密码 | 否（默认 root/123456） |
| `JWT_SECRET` | JWT 签名密钥，≥32 字节随机串 | 生产必填 |
| `COS_SECRET_ID` / `COS_SECRET_KEY` | 腾讯云 COS 密钥 | 用 COS 时必填 |
| `COS_REGION` / `COS_BUCKET` | 存储桶地域与名称（含 APPID 后缀） | 用 COS 时必填 |
| `STORAGE_TYPE` | `cos`（默认）或 `local` | 否 |
| `AI_LLM_API_KEY` / `AI_LLM_MODEL` | 大模型 Key 与模型（OpenAI 兼容协议，默认 `qwen-flash`） | 用 AI 时必填 |

## 部署

```bash
cd deploy
cp .env.example .env      # 按注释填数据库密码、JWT_SECRET、COS / AI Key
docker compose up -d --build
```

`mysql` 只绑定 `127.0.0.1:3306` 不暴露公网，`backend` 仅内网可达，`frontend` 用 Nginx 对外提供 80。从裸服务器开始（域名、HTTPS、防火墙、备份、Jenkins 自动发布）的完整步骤见 [deploy/DEPLOY.md](deploy/DEPLOY.md)。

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
│           ├── application.yml / -dev.yml / -prod.yml   公共 / 本地 / 生产配置
│           └── db/migration/                            建表与增量 SQL
├── frontend/                Vue 3 前端（Vite，dev 端口 5173）
├── deploy/                  服务器部署：docker-compose、Dockerfile、部署与 Jenkins 文档
├── docker-compose.yml       生产编排（MySQL + 后端 + Nginx）
├── 族谱批量导入模板.xlsx      整族数据批量录入模板（10 个工作表）
└── 项目使用说明.md            逐页面的使用手册
```

## 深挖：族谱渲染的定制实现

> 这一块是整个项目改造最深的模块。数据建模在 [genealogyLayout.ts](frontend/src/utils/genealogyLayout.ts)，节点在 [CoupleNode.vue](frontend/src/views/family/components/tree/CoupleNode.vue) / [SingleNode.vue](frontend/src/views/family/components/tree/SingleNode.vue)，画布交互在 [FamilyTree.vue](frontend/src/views/family/FamilyTree.vue)。

<details>
<summary><b>一、先把「人」建模成「家庭单元」</b></summary>

普通树是「一人一节点」，夫妻要额外连婚姻边，子女只能挂父或母，一夫多妻时必有一方挂错。这里先把关系折叠成家庭单元再参与布局：

- 只取**存续婚姻**（无离婚日期），按 `正室优先 → id 升序` 选每人的主婚姻
- 双方**互为主婚姻** → 合并为 `couple` 节点（`m-{marriageId}`），子女挂在这个「夫妻整体」下
- 侧室 / 续弦 → 独立单人节点，用**粉色虚线**婚姻边连回主节点，自成一支
- 子女挂载**优先母节点**（父母不在同一家庭单元时），避免子女被父系规则拆散
- 根节点排序：夫妻节点优先，子树越大越靠左

</details>

<details>
<summary><b>二、走线：注册专用 router，画出族谱的直角总线</b></summary>

内置 router 出来的是平滑曲线或随机折线，而族谱必须是「父底中垂直引出 → 同父子女共用水平总线 → 垂直落到子顶中」：

```ts
Graph.registerRouter('family-tree', function (this: any) {
  const { x: sx, y: sy } = this.sourceAnchor // 父节点底部中心
  const { x: tx, y: ty } = this.targetAnchor // 子女节点顶部中心
  const busY = Math.min(sy + 14, ty - 20)    // 固定引出 14px，间距过近时取安全值
  return [
    { x: sx, y: sy },
    { x: sx, y: busY },
    { x: tx, y: busY }, // 同父子女共享这条水平线，视觉上连成一根总线
    { x: tx, y: ty },
  ]
})
```

配套自定义边 `family-tree-edge`：终点落 3px 装饰圆点、`connector: rounded(6px)` 柔化拐角、端点用 `connectionPoint: { name: 'anchor' }` 而非默认的 `boundary`——后者按 DOM 边界求交点，亚像素误差会让连线在节点边缘拐一下。

</details>

<details>
<summary><b>三、节点：用 Vue 组件渲染，而不是画 SVG</b></summary>

节点是 X6 的 Vue Shape，一个节点就是一个 Vue 组件：

- **夫妻节点是「双圆连体」**：两个 58px 圆用负 margin 重叠成花生形，DOM 顺序倒置 + `row-reverse`，保证左（夫）圆压住右（妻）圆
- 有头像画头像，没有就取**姓氏首字**兜底 + 性别底色（男米金 / 女粉），楷体
- 节点内**只显示姓名**，生卒、配偶、小传收进档案抽屉——族谱要让人一眼看清结构
- 节点锁死不可拖动（`interacting: { nodeMovable: false }`），用户怎么点都不会弄乱排版

</details>

<details>
<summary><b>四、移动端踩过的坑（真正的成本在这里）</b></summary>

| 现象 | 根因 | 处理 |
|---|---|---|
| iOS 拖动/缩放画布，节点圆圈「脱离」跑到原点 | `foreignObject` 内用了 `z-index` / `position`，WebKit 拆出独立合成层，不跟随画布变换 | 节点内**禁用 z-index / position**，叠层靠 DOM 顺序 |
| 头像错位、残留重影 | `<img>` 是独立替换元素，同样不跟随变换 | 头像统一改用 `background-image` |
| 平移时撕裂、残影 | WebKit 光栅缓存不失效 | pan 时逐帧 `display:none` + 读 `offsetHeight` 强制整层重绘；**只对 WebKit 开启**（安卓 Chrome 逐帧 reflow 会打断手势流，整页卡死） |
| 双指缩放没反应 | X6 不派发 pan 事件，捏合不触发缩放 | 自监听双指距离算 scale，围绕两指中点 `zoom`，`preventDefault` 防画布漂移 |
| iPhone 长按误开档案 | 触摸后浏览器补发合成 mouse/click，时序不可控 | **弃用 X6 click**：鼠标走 pointer、触摸走 touch，一有位移即取消，按住 500ms 判长按 |
| 安卓单击时好时坏 | 手势机制打断 pointer 流 | 触摸判定独立走 touch 链，开抽屉后短窗口内吞掉合成 click |

</details>

<details>
<summary><b>五、布局与交互</b></summary>

- 布局用 `@antv/layout` 的 **dagre**（TB，ranksep 150 / nodesep 120），同辈严格同一水平线居中；没有连线的人物先剔除（否则 dagre 全堆在原点），主图排完再单独排一行放底部
- 交互：hover / 长按看「TA 是我什么人」、单击开档案抽屉、分户切换重绘、导出长图 PNG、滚轮与双指缩放
- 人物操作：新增 / 编辑 / 合并重名 / 删除进回收站 / 添加配偶 / 离婚，改完重建画布实例（复用实例重绘会残留状态）

</details>

## 路线图

- [x] **M0** 骨架：注册登录、JWT、统一响应、建表
- [x] **M1** 建族 / 加入家族、双层权限、分户管理、族谱 CRUD + 树图
- [x] **M2** 时间轴、家族历史（版本）、家史博物馆（多文件 + 三维浏览）
- [x] **M3** 公告、留言墙、通讯录、个人中心、通知系统
- [x] **M4** 生产上线：Docker 编排 + Nginx + Jenkins 自动发布
- [ ] **M5** 小程序端（复用同一套 API）
- [ ] **M6** 族谱批量导入向导（Excel 模板已提供）

## 参与贡献

1. Fork 并新建分支：`git checkout -b feature/xxx`
2. 遵循后端分层规范（controller 不含业务逻辑，service 接口与实现分离）
3. 提交前确认没有把密钥、`.env`、数据库 dump 带进来
4. 提 PR 并说明改动点，欢迎 Issue 讨论需求

## 许可证

[MIT](LICENSE) —— 可自由使用、修改、商用，保留版权声明即可。
