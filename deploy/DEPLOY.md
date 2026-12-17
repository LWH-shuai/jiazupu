# 家族传承平台 Docker 部署说明书（小白版 · Debian 服务器）

> 适用：全新 **Debian** Linux 服务器（4 核、内存 4G 以上最佳），从零开始用 Docker 部署整套系统。
> 你不需要会 Linux，只需要：会用 SSH 登录、能把下面的命令复制粘贴执行。
> 每条命令下面都有「→ 这是在干嘛」的解释，看懂了再执行，心里有底。

---

## 零、先搞懂几个词（30 秒）

| 词 | 大白话解释 |
|---|---|
| 镜像（Image） | 一个软件的"安装包"，比如 MySQL 镜像 = 装好 MySQL 的系统盘 |
| 容器（Container） | 用镜像启动起来的"运行中的软件"。一个容器 = 一个独立小电脑 |
| Docker | 管理这些容器的工具。我们要装它 |
| docker compose | 一个"总指挥"文件，一条命令把 3 个容器按顺序全部启动 |
| 数据卷（Volume） | 容器删了数据就没了？数据卷 = 把数据存在容器外面的硬盘上，删容器不丢数据 |
| SSH | 在你电脑上远程操作服务器的方式（输入命令的窗口） |

**我们最终要跑 3 个容器：**

```
浏览器
   │ 输入 http://服务器IP（80 端口）
   ▼
┌─────────────────────┐     /api/* 请求转发     ┌──────────────────┐
│ ① frontend 容器      │ ──────────────────────▶ │ ② backend 容器    │
│  nginx 网页服务器     │                         │  Java 后端程序    │
│  （存放网页文件）     │                         │  （JDK 21）      │
└─────────────────────┘                         └────────┬─────────┘
                                                         │ 3306（只在内部）
                                                ┌────────▼─────────┐
                                                │ ③ mysql 容器      │
                                                │  数据库（存数据）  │
                                                └──────────────────┘
```

---

## 一、SSH 登录服务器

先在云厂商控制台找到服务器的 **公网 IP** 和 **root 密码**（买服务器时设置的，忘了可以控制台重置）。

在你 Windows 电脑上打开 PowerShell（按 Win 键 → 输入 powershell → 回车），执行：

```bash
ssh root@服务器IP
```

> → 这是在干嘛：用 SSH 连上你的服务器。`root` 是管理员账号名，换成你的服务器 IP。
> 首次连接会问 `Are you sure you want to continue connecting?`，输入 `yes` 回车，再输入密码（**输入时屏幕不会显示任何字符，这是正常的**），回车。

看到类似 `root@xxx:~#` 的提示符，说明你已经在操作服务器了。

## 二、服务器初始化（新服务器必做，只做一次）

### 1. 更新系统软件源

```bash
apt update && apt upgrade -y
```

> → 这是在干嘛：`apt` 是 Debian 的软件管理器。这条命令更新"软件清单"并把已有软件升到最新，相当于手机"系统更新"。会花 1~3 分钟。
> ✅ 成功标志：滚动刷完一堆文字后回到 `root@xxx:~#` 提示符，**没有红色 error 字样**即成功（中间出现配置询问的粉色界面就按回车默认）。

### 2. 安装几个小工具

```bash
apt install -y curl vim nano
```

> → 这是在干嘛：安装 3 个常用小工具：
> - `curl`：命令行版的浏览器，用来测试网站通不通
> - `vim` / `nano`：文本编辑器（后面改配置文件用，**推荐用 nano，简单**）
> ✅ 成功标志：回到提示符，无红色 error。可再执行 `curl --version` 验证，能输出版本号即 OK。

### 3. 安装 Docker（核心）

```bash
curl -fsSL https://get.docker.com -o get-docker.sh && sh get-docker.sh --mirror Aliyun
```

> → 这是在干嘛：下载 Docker 官方安装脚本并用阿里云镜像源安装（国内下载快）。
> `curl -o` = 把网页内容保存成文件；`sh` = 运行这个文件。安装约 2~5 分钟。
> ✅ 成功标志：最后几行出现类似 `Docker version 2x.x, build xxx`，无红色报错。

```bash
systemctl enable --now docker
```

> → 这是在干嘛：让 Docker **现在启动**（`--now`）并且**开机自动启动**（`enable`），以后服务器重启不用手动开。
> ✅ 成功标志：执行后**没有任何输出**直接回到提示符——Linux 的习惯：没消息就是好消息。

```bash
docker --version
```

> → 这是在干嘛：验证装好了没。
> ✅ 成功标志：显示 `Docker version 2x.x, build xxx`。若显示 `command not found` 说明没装好，重跑第 3 步。

### 4. 配置国内镜像加速

Docker 默认从国外下载镜像，很慢，改用国内加速源：

```bash
mkdir -p /etc/docker && nano /etc/docker/daemon.json
```

> → 这是在干嘛：创建 Docker 配置目录并用 nano 编辑器打开（新建）配置文件。

把下面内容**原样粘贴**进去（粘贴用鼠标右键），然后按 `Ctrl+O` 保存、回车确认、`Ctrl+X` 退出：

```json
{
  "registry-mirrors": [
    "https://docker.m.daocloud.io",
    "https://dockerproxy.com"
  ]
}
```

> → 这是在干嘛：告诉 Docker"以后下载镜像走国内加速站"。

```bash
systemctl daemon-reload && systemctl restart docker
```

> → 这是在干嘛：重新加载配置并重启 Docker，让加速设置生效。
> ✅ 成功标志：无任何输出回到提示符。可执行 `docker info | grep -A 2 Mirrors` 验证，能看到上面的加速地址即生效。

### 5. 云厂商控制台：开放端口（重要！）

回到你买服务器的网站（阿里云/腾讯云控制台），找到 **安全组** 或 **防火墙** 规则，添加两条：

| 端口 | 用途 | 来源 |
|---|---|---|
| 22 | SSH 远程连接（一般默认已开） | 0.0.0.0/0 |
| 80 | 网站访问 | 0.0.0.0/0 |

> → 这是在干嘛：云服务器默认"门窗全关"，要去控制台开两个口：22 给你自己远程连接用，80 给访客看网站用。
> **3306（数据库）和 8080（后端）千万不要开放**，防止被黑客攻击。

## 三、本地打包（在你 Windows 电脑上操作）

> → 为什么要打包：服务器上只放"成品"，打包在本地做。打包 = 把源代码变成可运行的东西。

### 1. 打包后端（Java 程序）

```powershell
cd D:\桌面\Famliy\backend
mvn package -DskipTests
```

> → 这是在干嘛：用 Maven 把后端源代码编译打成一个 jar 文件（一个包含全部后端程序的单文件）。
> `-DskipTests` = 跳过测试（打包快一些）。
> 成功后产物在 `backend\target\family-heritage-0.1.0.jar`。
> ✅ 成功标志：控制台最后几行出现绿色 **BUILD SUCCESS**。若出现 BUILD FAILURE，把报错贴给我。

### 2. 打包前端（网页文件）

```powershell
cd D:\桌面\Famliy\frontend
npm run build
```

> → 这是在干嘛：把 Vue 前端项目压缩成一批静态网页文件（html/js/css），输出到 `frontend\dist\` 文件夹。
> ✅ 成功标志：结尾显示 `✓ built in xx.xx秒`；查看 `frontend\dist\` 文件夹里有 `index.html` 和 `assets` 目录。

### 3. 把产物放进部署目录

```powershell
Copy-Item D:\桌面\Famliy\backend\target\family-heritage-0.1.0.jar D:\桌面\Famliy\deploy\backend\
Copy-Item -Recurse -Force D:\桌面\Famliy\frontend\dist D:\桌面\Famliy\deploy\frontend\dist
```

> → 这是在干嘛：把 jar 和 dist 复制到 `deploy` 部署文件夹里对应位置（这两个就是待会上传到服务器的"货"）。
> ✅ 成功标志：无报错；打开 `deploy\backend\` 能看到 jar 文件、`deploy\frontend\dist\` 能看到 index.html。

## 四、上传文件到服务器

```bash
scp -r D:\桌面\Famliy\deploy root@服务器IP:/opt/family
```

> → 这是在干嘛：`scp` = 通过 SSH 复制文件到服务器（类似网盘上传）。`-r` = 传整个文件夹。
> 这条在 **Windows PowerShell** 里执行，会把整个 deploy 目录传到服务器的 `/opt/family` 目录。
> ✅ 成功标志：每个文件后面出现 `100%` 进度条，最后回到提示符且无 `Connection refused` 等报错。输入的密码是服务器密码。

传完在服务器上确认（回到服务器的 SSH 窗口）：

```bash
ls /opt/family
```

> → 这是在干嘛：`ls` = 查看文件夹里有什么。应看到 `backend  frontend  mysql  docker-compose.yml  .env.example`。
> ✅ 成功标志：列出的文件和本地 deploy 一致，没有缺项。

## 五、数据库搬家（把本地开发的数据带到服务器）

服务器数据库是空的，直接把你本地开发库**完整导出**再导入，数据和表结构一步到位。

### 1. 在本地导出数据库（Windows PowerShell）

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" -uroot -p你的本地密码 --databases family_heritage --default-character-set=utf8mb4 --single-transaction --routines > D:\桌面\Famliy\deploy\mysql\init\01-full.sql
```

> → 这是在干嘛：`mysqldump` = MySQL 自带的"导出工具"，把整个数据库变成一个 .sql 文件（里面是建表+数据的 SQL 语句）。
> - `-uroot -p密码`：用你本地开发库的账号（默认 root / 123456）
> - `--databases family_heritage`：导出哪个库
> - `--default-character-set=utf8mb4`：保证中文不乱码
> - `--single-transaction`：导出时不锁表
> - `> 文件名`：把导出结果存成文件
> ✅ 成功标志：命令执行完回到提示符，查看 `D:\桌面\Famliy\deploy\mysql\init\01-full.sql` **存在且大小有几十 KB 以上**（用记事本打开能看到 `CREATE TABLE` 和中文数据）。
> ⚠️ 若提示 mysqldump 不是内部命令：说明路径不对，打开 `C:\Program Files\MySQL\` 找到你的实际版本目录调整。

**注意：文件必须命名为 `01-full.sql`**，因为 MySQL 容器第一次启动时会自动执行 `mysql/init/` 文件夹里的 .sql 文件，实现"开箱自动建库"。

### 2. 单独上传这个 SQL 文件

```powershell
scp D:\桌面\Famliy\deploy\mysql\init\01-full.sql root@服务器IP:/opt/family/mysql/init/
```

> ✅ 成功标志：`100%` 进度条完成。可在服务器执行 `ls -la /opt/family/mysql/init/` 确认文件存在、大小和本地一致。

## 六、填写密钥配置（.env 文件）

回到 **服务器** 的 SSH 窗口：

```bash
cd /opt/family
cp .env.example .env
nano .env
```

> → 这是在干嘛：`cd` = 进入部署目录；`cp` = 复制模板一份成正式配置文件 `.env`；`nano` 打开编辑它。
> ✅ 成功标志：屏幕出现可编辑的文件内容（顶部有文件名 `.env`）。改完 `Ctrl+O` 回车 `Ctrl+X` 保存退出。
> ⚠️ 检查方法：`cat .env`（打印文件内容），确认每个 `=` 后面都填了值、没有漏项。

把里面的每一项 `=` 后面填上真实值（打字/粘贴）：

| 变量 | 填什么 | 去哪拿 |
|---|---|---|
| DB_ROOT_PASSWORD | 自定一个强密码 | 自己编，如 `Fam@2026!mysql` |
| DB_USERNAME / DB_PASSWORD | 都填 root 和上面同一个密码 | 首次部署用 root 最省事（dump 里已有账号数据） |
| JWT_SECRET | 一串随机字符（下面教生成） | 见下方命令 |
| COS_SECRET_ID / COS_SECRET_KEY | 腾讯云 API 密钥 | 腾讯云控制台 → 访问管理 → API 密钥管理 |
| COS_REGION / COS_BUCKET | 地域填 `ap-guangzhou`（按需改），存储桶填你自己的桶名（含 APPID 后缀） | 腾讯云控制台 → 对象存储 → 存储桶列表 |
| AI_LLM_API_KEY | 阿里云百炼 API Key | 阿里云百炼控制台 → API-KEY 管理 |

生成 JWT 密钥：另开一个 SSH 窗口执行：

```bash
openssl rand -base64 48
```

> → 这是在干嘛：`openssl rand` = 生成一串随机字符（用于给登录令牌加密签名，防伪造）。把输出的整串复制填到 JWT_SECRET= 后面。
> ✅ 成功标志：输出一行 64 位左右的乱码字符串（如 `a3Bf9x...==`）。复制时注意别带上多余空格或换行。

填完按 `Ctrl+O` 保存 → 回车 → `Ctrl+X` 退出。

## 七、启动！与验证

### 1. 一键启动全部容器

```bash
cd /opt/family
docker compose up -d
```

> → 这是在干嘛：`docker compose up` = 按 docker-compose.yml 的安排创建并启动 3 个容器；
> `-d` = 后台运行（不占着当前窗口）。**首次执行会下载镜像+构建，需要 3~10 分钟**，请耐心等。
> ✅ 成功标志：最后输出三行 `✔ Container family-mysql  Started` / `family-backend  Started` / `family-frontend  Started`。若出现红色 `Error response from daemon`，把报错贴给我。

### 2. 查看容器状态

```bash
docker compose ps
```

> → 这是在干嘛：列出 3 个容器及其状态。
> ✅ 成功标志：三个容器 **STATUS 都是 Up**（mysql 那行还会显示 `(healthy)`，它要先初始化约半分钟才变 healthy）。有 `Exited` 或 `Restarting` 就是没起来，去看日志。

### 3. 看后端启动日志（报错排查全靠它）

```bash
docker compose logs -f backend
```

> → 这是在干嘛：实时滚动显示后端日志（类似在电脑上 IDEA 控制台）。按 `Ctrl+C` 退出日志（不影响运行中的容器）。
> ✅ 成功标志：出现 `Started FamilyHeritageApplication in x.xx seconds`。若反复出现红字 `APPLICATION FAILED TO START`，多数是 .env 没填对，看报错里缺哪个变量。

### 4. 测试网站

在你 Windows 电脑浏览器输入：

```
http://服务器IP
```

> 出现登录页、验证码图片能显示、能用账号登录 → **部署成功！**

也可以在服务器上用命令自测接口通不通：

```bash
curl -I http://127.0.0.1/api/v1/auth/captcha
```

> → 这是在干嘛：在服务器内部模拟一次"打开验证码接口"的请求（`-I` = 只看响应头）。
> ✅ 成功标志：第一行输出 `HTTP/1.1 200`。说明 nginx → 后端 → 数据库整条链路都通了。

---

## 八、绑定域名（不用 SSL 证书，HTTP 直接访问）

用 IP 访问不好记，绑定域名后访问 `http://你的域名` 即可。**全程只需要两步：备案 + 解析。**

### 第 1 步：买域名 + 备案（国内服务器必须）

- 阿里云/腾讯云上买域名（几十元/年，`.com` / `.cn` 都行）
- **重要**：服务器在国内（阿里云/腾讯云大陆地域），域名必须 **ICP 备案**后才能通过 80 端口访问，否则会被运营商拦截。控制台搜「ICP 备案」按流程办，一般 1~2 周。备案期间可以继续用 IP 访问，不影响已部署的系统。

### 第 2 步：域名解析（让域名指向你的服务器）

在域名控制台 → **DNS 解析 / 云解析** → 添加记录：

| 记录类型 | 主机记录 | 记录值 |
|---|---|---|
| A | `@` | 你的服务器公网 IP |
| A | `www` | 你的服务器公网 IP |

> → 这是在干嘛：告诉全网"访问 example.com 就去这个 IP 找"。`@` = 裸域名，`www` = www 开头的。
> 生效需要几分钟到几小时。验证：本地 PowerShell 执行 `ping example.com`（换成你的域名）。
> ✅ 成功标志：返回的 IP 就是你服务器的公网 IP；随后浏览器打开 `http://example.com` 能看到登录页。**若 ping 不通，多半是备案还没通过**。

### 第 3 步：完成，直接访问

解析生效后浏览器访问 `http://example.com` 就能打开网站（nginx 配置 `server_name _` 表示接受任何域名，**不需要改任何配置文件**）。

> 进阶提示：以后想上 HTTPS（地址栏带 🔒、防运营商劫持），再来找我，加一份证书和几行 nginx 配置就行，现在的架构完全兼容。

---

## 九、日常运维（记好这几条命令）

所有命令都在服务器的 `/opt/family` 目录下执行（先 `cd /opt/family`）。

### 查日志（出问题先看后端日志）

```bash
docker compose logs -f backend      # 后端日志（Java 报错都在这）
docker compose logs -f frontend     # nginx 访问日志
docker compose logs -f mysql        # 数据库日志
docker compose logs --tail=100 backend   # 只看最近 100 行
```

> ✅ 成功标志：能正常滚动输出日志内容；`--tail=100` 方式显示 100 行后自动回到提示符。

### 重启 / 停止 / 启动

```bash
docker compose restart backend      # 只重启后端
docker compose down                 # 全部停止（数据不丢，数据在数据卷里）
docker compose up -d                # 再次全部启动
```

> ✅ 成功标志：`restart` 显示 `Started`；`down` 显示三个 `Removed`；`up -d` 显示三个 `Started`。执行后用 `docker compose ps` 复核全是 Up。

### 版本更新（改了代码要发布新版本）

```powershell
# ① 本地重新打包（重复第三章的 1、2、3 步）
# ② 重新上传产物：
scp D:\桌面\Famliy\backend\target\family-heritage-0.1.0.jar root@服务器IP:/opt/family/deploy/backend/
scp -r D:\桌面\Famliy\frontend\dist root@服务器IP:/opt/family/deploy/frontend/
```

```bash
# ③ 服务器上重建镜像并重启（数据库数据不受影响）
cd /opt/family
docker compose up -d --build
```

> ✅ 成功标志：先输出构建过程（`DONE`/`writing image`），最后三行 `Started`；浏览器打开网站验证新功能生效。

### 数据库每日自动备份

```bash
mkdir -p /opt/family/backup
crontab -e
```

> → 这是在干嘛：`crontab -e` = 编辑系统的"定时任务表"（Linux 自带的闹钟）。在打开的文件**末尾**添加这一行：
> ✅ 成功标志（编辑完成）：nano 保存退出后提示 `installing new crontab`。可执行 `crontab -l` 复核，列表里有你刚加的那行。

```
0 3 * * * docker exec family-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --databases family_heritage --single-transaction --default-character-set=utf8mb4' | gzip > /opt/family/backup/db_$(date +\%Y\%m\%d).sql.gz && find /opt/family/backup -name "*.sql.gz" -mtime +7 -delete
```

> → 这是在干嘛：每天凌晨 3 点，自动把数据库完整备份成压缩包存到 `/opt/family/backup/`，只保留最近 7 天，防止数据丢失。
> 保存方法同 nano：`Ctrl+O` 回车 `Ctrl+X`。
> ✅ 成功标志（备份生效）：第二天早上执行 `ls /opt/family/backup/`，能看到 `db_日期.sql.gz` 文件（大小和数据库相当）。

### 恢复备份（万一出事）

```bash
gunzip < /opt/family/backup/db_20260925.sql.gz | docker exec -i family-mysql mysql -uroot -p'你的root密码'
```

> → 这是在干嘛：解压备份文件并灌回数据库。
> ✅ 成功标志：命令执行完无报错回到提示符；浏览器登录系统，能看到备份时刻的数据。

---

## 十、常见问题（FAQ）

| 现象 | 原因与解决 |
|---|---|
| 上传大视频报 413 错误 | 文件超过 nginx 限制。配置里已放行到 1GB（`client_max_body_size 1100m`），若你改过 nginx.conf 检查该项 |
| AI 问答不是打字机效果、一次性蹦出来 | SSE 流被 nginx 缓冲了。确认 nginx.conf 里 `proxy_buffering off` 存在 |
| 页面显示时间差 8 小时 | 时区问题。compose 和 Dockerfile 里都设了 `TZ=Asia/Shanghai`，检查是否被改动 |
| 数据库里没有数据/表 | `mysql/init/01-full.sql` 缺失或没传上去。补传后执行 `docker compose down -v` 再 `docker compose up -d`（**注意：-v 会清空数据库重来，只适合首次部署**） |
| 族谱导出长图头像空白 | 已实现走后端同源代理取图，无需配置 COS CORS；若仍空白，`docker compose logs backend` 看「COS 读取对象失败」相关报错 |
| 登录报 JWT/JWT_SECRET 异常 | .env 里 JWT_SECRET 没填或太短（必须 ≥32 字节），填好后 `docker compose up -d` 重启 |
| 验证码图片刷不出来 | 后端容器没起来。`docker compose ps` 看状态 + `docker compose logs backend` 查报错（多半是 .env 缺变量） |
| 接口文档（Swagger）打不开 | 正常！生产环境已主动关闭，防止接口暴露 |
| 命令输错提示 Permission denied | 前面加 `sudo ` 再执行（如果你不是用 root 登录） |
| 域名访问打不开 | 按顺序查：① 国内服务器域名是否已完成 **ICP 备案**（未备案直接拦截）② DNS 解析是否生效（`ping 域名` 看是不是你的 IP）③ 云安全组是否放行 80 |

---

## 十一、上线前安全清单

- [x] MySQL 端口只绑定 `127.0.0.1`（配置已写死），公网无法直连数据库
- [x] `.env` 含全部密钥——**千万不要把它传到 Git 仓库**（只提交 .env.example）
- [x] JWT_SECRET 已换成随机新生成的（不是开发时的默认值）
- [x] COS 密钥只存在服务器 .env 里，代码库中无明文
- [x] 生产环境接口文档已关闭
- [x] 云安全组只放行 22 / 80
- [x] 已绑定域名（备案完成 + 解析生效），用 http://域名 访问

---

## 附：服务器上的文件都有什么用

```
/opt/family/
├── docker-compose.yml      ← 总指挥：定义 3 个容器怎么启动、怎么连接
├── .env                    ← 你的密码和密钥（ secrets 全在这，勿外传）
├── .env.example            ← 配置模板（.env 的原件备份）
├── backend/
│   ├── Dockerfile          ← 后端镜像的"安装说明书"
│   └── family-heritage-*.jar  ← 后端程序本体（每次更新替换它）
├── frontend/
│   ├── Dockerfile          ← 前端镜像的"安装说明书"
│   ├── nginx.conf          ← 网页服务器的转发规则
│   └── dist/               ← 前端网页文件本体（每次更新替换它）
├── mysql/
│   └── init/01-full.sql    ← 首次启动自动导入的数据库脚本
└── backup/                 ← 每日自动备份存放处
```
