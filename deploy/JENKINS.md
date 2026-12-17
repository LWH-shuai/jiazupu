# Jenkins 自动部署手册（家族传承平台）

> 适用环境：Debian 服务器（Docker 部署）+ Windows 本地开发机
> 目标：代码 push 到 Gitee 后，Jenkins 自动完成「拉代码 → 编译前后端 → 重建容器 → 网站上线」，全程无需手动打包上传。

---

## 一、方案总览

```
你改代码 → git push 到 Gitee → Gitee webhook 通知服务器上的 Jenkins
→ Jenkins 拉取代码 → 同步到 /opt/family → docker compose 自动编译并重建前后端
→ 网站更新（MySQL 和数据全程不动）
```

| 步骤 | 在哪做 | 做什么 |
|---|---|---|
| 第一步 | 本地 Windows | 安装 Git |
| 第二步 | Gitee + 本地 | 建私有仓库，推送源码 |
| 第三步 | 服务器 | 安装 Jenkins（Docker 方式） |
| 第四步 | 服务器网页 | Jenkins 初始化配置 |
| 第五步 | Gitee | 配置 webhook 自动触发 |
| 第六步 | 本地 | 日常使用：三条命令发布 |

### 本次新增的项目文件（已创建好，随 git 一起推送）

| 文件 | 作用 |
|---|---|
| `backend/Dockerfile` | 多阶段构建：容器内自动 `mvn package`，**不再需要本地打 jar** |
| `backend/settings.xml` | Maven 阿里云镜像（构建加速） |
| `frontend/Dockerfile` | 多阶段构建：容器内自动 `npm run build`，**不再需要本地打 dist** |
| `frontend/nginx.conf` | nginx 配置（与原 deploy 版一致） |
| `docker-compose.yml`（项目根） | 新版权威编排：build 指向源码目录，`name: family` 保证与现有容器/数据卷无缝衔接 |
| `Jenkinsfile` | 流水线定义：同步代码 → 重建容器 |
| `deploy/jenkins/Dockerfile` | Jenkins 自身镜像（带 docker 命令行 + rsync） |
| `.gitignore`（已更新） | 排除 `.env`、数据库 dump、jar、node_modules，**敏感文件绝不进仓库** |

---

## 二、第一步：本地安装 Git

> 📍 **执行位置：本地 Windows 电脑**

1. 下载：https://git-scm.com/download/win （Git for Windows，一路默认下一步）
2. 装完**新开一个终端**验证：

```bash
git --version
```

✅ 成功标志：显示 `git version 2.x.x`

3. 配置提交署名（随便写，只用于提交记录）：

```bash
git config --global user.name "你的名字"
git config --global user.email "你的邮箱"
```

---

## 三、第二步：注册 Gitee 并推送代码

1. 注册 https://gitee.com （手机号即可）
2. 右上角 **+** → 新建仓库：
   - 仓库名称：`family-heritage`
   - ✅ 勾选「私有」（源码不公开）
   - ❌ **不要**勾选任何「使用 Readme 初始化」选项
3. 在 `d:\桌面\Famliy` 打开终端，依次执行（把 URL 换成你自己的仓库地址）：

   > 📍 **执行位置：本地电脑**。打开终端的方法：文件管理器进入 `d:\桌面\Famliy` 文件夹 → 在顶部地址栏输入 `powershell` 按回车，会弹出一个黑色窗口，这就是「项目目录下的终端」。

```bash
git init
git add .
git commit -m "初始提交：家族传承平台源码"
git remote add origin https://gitee.com/你的用户名/family-heritage.git
git push -u origin master
```

- push 时弹窗输入 Gitee 用户名和密码
- ✅ 成功标志：Gitee 网页刷新后能看到 `backend/`、`frontend/`、`Jenkinsfile`、`docker-compose.yml` 等
- 🔒 安全确认：仓库里**看不到** `.env`、`mysql/init/*.sql`、任何 `.jar`、`node_modules`（被 .gitignore 挡住，本来就不该看到）

---

## 四、第三步：服务器安装 Jenkins

### 4.1 放行端口

腾讯云控制台 → 防火墙 → 添加规则：**TCP 8888**，来源 `0.0.0.0/0`（Jenkins 网页 + webhook 回调都要用）

### 4.2 上传文件

> 📍 **执行位置：本地 SFTP 工具**（就是之前上传 dist/jar 用的那个文件传输面板）。

把本地 `deploy/jenkins/` 文件夹上传到服务器 `/opt/jenkins/`（SFTP 拖拽即可，里面只有一个 Dockerfile）

### 4.3 加 swap（防止构建时内存吃紧，一次性）

> 📍 **执行位置：服务器 SSH 终端**——就是之前部署时敲 `docker compose up -d` 的那个黑色命令行窗口（SSH 登录服务器后）。

```bash
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab
free -h
```

✅ 成功标志：`free -h` 输出里 Swap 一行显示约 2.0Gi

### 4.4 构建并启动 Jenkins

> 📍 **执行位置：服务器 SSH 终端**（同一个窗口）。

```bash
cd /opt/jenkins
docker build -t family-jenkins .
docker run -d --name jenkins --restart unless-stopped \
  -p 8888:8080 -p 50000:50000 \
  -v jenkins_home:/var/jenkins_home \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v /usr/bin/docker:/usr/bin/docker \
  -v /usr/libexec/docker/cli-plugins:/usr/local/lib/docker/cli-plugins:ro \
  -v /opt/family:/opt/family \
  family-jenkins
```

> 参数含义：`8888` 网页端口；`docker.sock` 挂载让 Jenkins 能操作宿主机 Docker；`/usr/bin/docker` 挂载让容器直接用宿主机的 docker 命令；`cli-plugins` 挂载让容器里能用 `docker compose`；`/opt/family` 挂载让流水线能把代码同步进部署目录。
>
> ⚠️ 镜像名统一用 `family-jenkins`，构建和 run 两处必须一致。
> ⚠️ 若第一步 `ls` 确认插件在 `/usr/local/lib/docker/cli-plugins/` 而非 `/usr/libexec/...`，把对应挂载行的左边路径改过来。

**验证容器内 docker 可用**（启动后执行）：

```bash
docker exec jenkins docker version
docker exec jenkins docker compose version
```

两条都能打印版本号即成功。

### 4.5 获取初始管理员密码

> 📍 **执行位置：服务器 SSH 终端**（同一个窗口）。

```bash
docker logs jenkins 2>&1 | grep -A 5 "initialAdminPassword"
```

输出里两个星号之间那串就是密码，复制下来。

✅ 成功标志：浏览器打开 `http://服务器IP:8888` 能看到 Jenkins 解锁页

---

## 五、第四步：Jenkins 网页初始化（约 10 分钟）

> 📍 **执行位置：浏览器**——打开 `http://服务器IP:8888` 后的所有操作都在网页上完成。

1. 打开 `http://服务器IP:8888`，粘贴初始密码 → 继续
2. 选「**安装推荐插件**」（Install suggested plugins），等待自动安装
3. 创建管理员账号（用户名密码自己定，记好）
4. **装 Gitee 插件**：系统管理 → 插件管理 → Available plugins → 搜索 `Gitee` → 勾选安装 → 重启 Jenkins（页面有一键重启）

> 如果搜索不到 Gitee 插件：先在 Advanced（高级）页点 Update 更新插件源，或直接跳过第五步改用「轮询」（见 5.3 备选方案）。

5. **新建任务**：首页 → New Item → 名称 `family-deploy` → 类型选 **Pipeline（流水线）** → 确定
6. 任务配置页：
   - **构建触发器**：勾选 `Gitee webhook 触发构建`，页面会显示一个 URL，形如：

     ```
     http://服务器IP:8888/gitee-project/family-deploy
     ```

     **记下这个 URL**，第五步要用
   - 页面拉到 **Pipeline（流水线）** 区域：
     - Definition：选 `Pipeline script from SCM`
     - SCM：选 `Git`
     - Repository URL：`https://gitee.com/你的用户名/family-heritage.git`
     - Credentials：点添加 → Jenkins → 输入 Gitee 用户名和密码 → 保存后选中它
     - Branch Specifier：`*/master`
     - Script Path：保持默认 `Jenkinsfile`
7. 点 **保存**

---

## 六、第五步：Gitee 配置自动触发

> 📍 **执行位置：Gitee 网页**——打开你的仓库页面后操作。

1. Gitee 仓库页面 → **管理** → **WebHooks** → 添加 webHook
2. URL：填第四步记下的地址（`http://服务器IP:8888/gitee-project/family-deploy`）
3. WebHook 密码/签名密钥：留空
4. 勾选事件：**Push** 即可 → 添加

✅ 成功标志：Gitee WebHook 列表里那条记录点「测试」→ 返回 200，Jenkins 任务页多出一次构建

### 5.3 备选：轮询触发（不想配 webhook 时用）

Jenkins 任务 → 配置 → 构建触发器勾选 `Poll SCM` → 日程填 `H/5 * * * *`（每 5 分钟检查一次代码更新，有变化才构建）

---

## 七、第六步：验证与日常使用

### 7.1 首次构建验证

Jenkins 任务页 → 点 **Build Now（立即构建）**

- ⏱ 首次构建要下载 Maven + npm 依赖，约 **10~20 分钟**，属正常
- 点进左侧 Build History 的构建号 → Console Output 可以看实时日志
- ✅ 成功标志：日志最后出现 `========== 部署成功，网站已更新 ==========`
- 浏览器打开网站确认功能正常（Docker 有层缓存，之后每次构建只需 **2~5 分钟**）

### 7.2 日常发布（以后只需要这三条命令）

> 📍 **执行位置：本地电脑**——在 `d:\桌面\Famliy` 目录打开终端（文件管理器进入该文件夹 → 地址栏输入 `powershell` 回车）。

```bash
git add .
git commit -m "本次改了什么"
git push
```

push 后约 5 分钟自动上线，打包、上传、重启全部自动完成。

### 7.3 出问题想回滚

- 方式一：本地 `git revert` 撤销某次提交再 push（推荐，历史干净）
- 方式二：Jenkins 任务页 → Build History 里找一个之前**成功的构建** → 点进去 → **Rebuild**（重新跑一遍旧代码）

---

## 八、常见问题排查

| 现象 | 原因 | 处理 |
|---|---|---|
| Jenkins 页面打不开 | 8888 没放行 / 容器没起 | 检查安全组规则；`docker ps` 看 jenkins 容器状态；`docker logs jenkins --tail 50` 看日志 |
| 构建卡在 Maven 下载依赖 | 阿里云镜像偶发慢 | 等待；重新构建会走缓存 |
| 构建报 `docker: permission denied` | Jenkins 容器没拿到 docker 权限 | 确认启动命令带 `-v /var/run/docker.sock:/var/run/docker.sock`，且镜像用的是 `deploy/jenkins/Dockerfile` 构建的 `jenkins-family` |
| 构建报 `rsync: command not found` | 用了官方原版 Jenkins 镜像 | 同上，需用我们自定义的 `jenkins-family` 镜像 |
| push 后不自动构建 | webhook 未生效 | Gitee WebHook 页面看推送记录的响应码；检查 Jenkins Gitee 插件触发器是否勾选 |
| 服务器上 `.env` 被清空 | 正常流程不会发生（Jenkinsfile 已排除） | 若真的发生：按 DEPLOY.md 第六章重填 `.env`（MySQL 容器不受影响，改完 `docker compose up -d` 重建 backend） |

---

## 九、安全边界（务必知晓）

1. **`.env` 绝不进 git**：流水线同步代码时明确排除 `.env`，服务器配置永远不会被仓库覆盖
2. **数据库不受影响**：流水线只重建 `backend`，`family-mysql` 容器和数据卷全程不碰
3. **Gitee 仓库保持私有**：源码 + Jenkinsfile 只对你可见
4. **Jenkins 网页有密码**：管理员账号密码妥善保管；8888 端口暴露在公网，密码别设太简单
5. **手动部署流程退役**：项目根 `docker-compose.yml` 是新的权威版本；`deploy/` 旧文件留作备份。Jenkins 挂了的应急方案：服务器上 `cd /opt/family && docker compose up -d --build backend`

---

## 十、前端无感更新机制（已整合进流水线，无需手动迁移）

### 10.1 原理（两层保护）

| 层 | 机制 | 效果 |
|---|---|---|
| 部署侧 | frontend 容器改为 `nginx` 镜像 + 挂载 `frontend/www` 目录（不再 build 镜像）。流水线把新版构建到临时目录 → 落位 `www/v-<时间戳>` → **原子切换 `www/current` 软链接** | 发布 = 改一个软链接，**零 502、零中断**，nginx 容器全程不重启 |
| 页面侧 | 每个页面每分钟请求 `/build-version.json` 对比版本号，发现新版弹出右下角「平台已发布新版本，点击刷新体验」提示条；懒加载 chunk 失败时自动刷新一次兜底 | 正在浏览的旧页面最多 1 分钟内感知新版，用户点击或自动加载新版 |

服务器目录结构（流水线自动维护）：

```
/opt/family/frontend/
├── nginx.conf
├── node_modules/          # 构建依赖缓存（流水线自动维护）
└── www/
    ├── current -> v-1729… # 软链接：当前线上版本（原子切换）
    ├── v-1729…            # 最近 3 个版本（自动清理更早的）
    └── v-1728…            # 上一版，秒级回滚用
```

### 10.2 关键文件

| 文件 | 作用 |
|---|---|
| `docker-compose.yml` 的 frontend 服务 | `image: nginx:1.27-alpine` + 挂载 `./frontend/www`（:ro）和 `nginx.conf`（:ro） |
| `frontend/nginx.conf` | 三处 `root` 指向 `/usr/share/nginx/html/current`（软链接内）；`/build-version.json` 禁缓存 |
| `frontend/src/App.vue` | 版本轮询 + 更新提示条 |
| `frontend/src/main.ts` | `vite:preloadError` / `router.onError` 捕获 chunk 失败 → 自动刷新（30 秒防循环） |
| `Jenkinsfile` | 4 个 stage：同步代码 → 服务器上构建 → 落位+原子切换软链接+清理 → 容器收敛（幂等） |

### 10.3 本次部署会发生什么（全自动，无需手动操作）

- **首次运行流水线**：`docker compose up -d` 发现 frontend 定义变了（build 版 → 挂载版），自动重建一次——这是**唯一一次** 1~2 秒的容器切换中断，之后永久无感
- **之后的每次 push**：frontend 容器定义没变 → compose 完全不动它，只切软链接，真正零中断
- 后端更新仍走镜像重建，有 1~2 秒 API 瞬断——要完全无感需蓝绿双容器，小机性价比低，暂不做

### 10.4 前端秒级回滚

```bash
cd /opt/family/frontend/www
ls -dt v-*            # 查看保留的版本
ln -sfn "v-要回滚的版本号" .current-new && mv -Tf .current-new current
```

✅ 立即生效，无需重启任何容器。


