# 去淘书 · 校园图书交易平台

学生可以在同校找教材、发布闲置书、私信议价，选择面交或邮寄。认证商家可以管理多件库存和电子资料。平台提供独立的商家与管理后台，也有用于浏览、收藏和查看订单的微信小程序。

项目适合在本机跑通交易流程，也可以作为学习 Spring Boot、Vue 和数据库事务的毕业设计参考。初始化只写入图书分类。用户、书籍、订单和讨论由使用者自行创建。

[图文操作手册](docs/guide.md) · [支付配置](docs/payment.md) · [微信小程序](miniprogram/README.md)

![去淘书商城首页，支持按书名和学校找书](docs/images/mall.jpg)

## 用 Docker Compose 启动

准备带 Compose 的 Docker 环境。下列命令在含有 `compose.yaml` 的项目根目录运行。生成配置需要 Node.js 22，已有自备配置时可以跳过第一条命令。

```sh
node scripts/init-env.mjs
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

脚本会在根目录创建 `.env`，写入独立的数据库密码、Redis 密码、JWT 密钥和初始管理员凭据。已有文件会被保留。没有 Node.js 时，可以复制 [配置模板](.env.example) 为 `.env`，按下文填写后再启动。

- 打开 [商城](http://127.0.0.1:8088/mall) 或 [后台登录](http://127.0.0.1:8088/backend/login)。首次构建需要下载镜像和依赖。若首页暂时无法加载分类，可运行 `docker compose logs --tail=80 api` 查看启动状态。
- 管理员账号和密码见本机 `.env` 中的 `BOOTSTRAP_ADMIN`、`BOOTSTRAP_PASSWORD`。首次登录成功并妥善保存凭据后，清空这两项并运行 `docker compose up -d api`。已存在管理员时，启动参数不会重设其密码。
- 默认只向本机开放 Web 端口。MySQL 和上传文件分别存放在 `db-data` 和 `uploads` 卷中。停止服务用 `docker compose down`。数据库初始化脚本仅在数据卷为空时执行，更新代码前请备份数据和上传文件。

## 走一遍交易流程

1. 在商城注册两个普通账号。使用学校和学号注册时，选择同一学校和校区。若使用手机号注册，也可在设置中提交学校认证。手机号用作登录标识，换绑时校验当前密码，未接入短信服务。
2. 管理员从后台的用户管理审核学校身份。公共社区对登录用户开放，学校或校区圈只允许对应的已认证成员参与。管理员可以指定本地版主，处理举报、隐藏和恢复内容。
3. 用第一个账号发布一本闲置书，选择面交。用第二个账号搜索并收藏图书，打开详情或书单结算。建议用不同浏览器配置文件分别登录，避免同一浏览器的标签页共享会话。
4. 在收银台点击“确认付款”完成模拟付款，面交后由买家确认收货。快递订单要先由卖家填写单号。未支付订单在下单约 15 分钟后由定时任务检查并释放库存，进入沙箱对账的订单会先核实支付结果。
5. 交易完成后可从订单详情评价。个人之间买卖实体书，双方互评后立即公开。只有一方评价时，从提交时起满 7 天自动公开，追评不重新计时。商家订单和电子资料的评价提交后立即公开。
6. 想试多库存和电子资料时，可在个人主页申请入驻，由管理员审核。也可由管理员直接修改普通用户的商家身份。卖家从 `/backend/login` 的“卖家”页进入后台。电子资料付款后可在“电子书库”读取。手动下架保留库存，补货后需要自行上架。售罄商品补货后自动恢复在售。
7. 在后台“角色与子账号”创建角色并分配成员。用“子账号”入口登录，验证对应菜单和操作。平台用户管理、团队授权保留给主账号。角色权限修改从下一次接口请求生效，修改成员账号设置后需重新登录。

## 常用配置

| 变量 | 用途 |
| --- | --- |
| `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD` | 应用数据库密码和容器数据库管理员密码，分别设置。已有数据卷不会随配置文件自动改密 |
| `REDIS_PASSWORD` | Redis 密码。登录会话和请求限流依赖 Redis，请为不同部署使用独立的 Redis 实例或逻辑库 |
| `JWT_SECRET` | 会话签名密钥，至少 32 字节。更换后需重新登录 |
| `BOOTSTRAP_ADMIN` | 首个管理员用户名，以字母开头，4 至 32 个字母、数字或短横线 |
| `BOOTSTRAP_PASSWORD` | 首个管理员密码，12 至 128 个字符。首次创建时两项一起填写 |
| `CAMPUS_SITES` | 开放的学校与校区，以英文逗号分隔。留空允许自行填写学校 |
| `WEB_PORT` | Compose 的 Web 端口，默认 `8088` |
| `PAYMENT_MODE` | 默认 `mock` 只模拟付款。`sandbox` 需另配支付宝沙箱应用，见[支付说明](docs/payment.md) |

一个实例可以同时服务多所学校。配置示例如下。

```dotenv
CAMPUS_SITES=示例大学/东校区,示例大学/西校区,示例学院
```

同一学校的学号唯一。已设置校区的学校按校区划分本地讨论区，未设置校区的学校按学校划分。更换学校或校区后需重新审核。商城仍可跨校交易，只有已认证卖家的学校和校区参与对应筛选。

## 在本机开发

使用 JDK 21、Node.js 22.12 或更新的 22.x、MySQL 8 和 Redis。仓库包含 Maven Wrapper。默认按上海时区处理订单时间。

### 1. 建库

生成或填写 `.env`。在 MySQL 中准备空数据库 `campus_book_db`，字符集 `utf8mb4`。应用账号默认是 `campus`，应对该库有读写权限。用有建表权限的账号从项目根目录进入 MySQL 命令行，依次执行以下脚本。

```sql
CREATE DATABASE IF NOT EXISTS campus_book_db CHARACTER SET utf8mb4;
USE campus_book_db;
SOURCE database/schema.sql;
SOURCE database/team.sql;
SOURCE database/circles.sql;
SOURCE database/discovery.sql;
SOURCE database/payment.sql;
SOURCE database/categories.sql;
```

如果已有同名库，先另建空库并调整 `USE` 与 `DB_URL`。这些文件面向新安装，包含建表和建索引语句，请勿直接在已有业务库上重复执行。

### 2. 启动后端

将 `.env` 中的 `DB_PASSWORD` 和 `REDIS_PASSWORD` 改为现有服务的实际密码。根据需要增加以下配置。Redis 未设置密码时，可在仅限本地的开发环境中将 `REDIS_PASSWORD` 留空。

```dotenv
DB_USER=campus
DB_URL=jdbc:mysql://127.0.0.1:3306/campus_book_db?serverTimezone=Asia/Shanghai&characterEncoding=utf8&tinyInt1isBit=false
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_DB=0
SERVER_PORT=8080
```

Windows PowerShell 下运行

```powershell
.\mvnw.cmd -B -ntp package
node scripts/start-api.mjs
```

macOS 或 Linux 下运行

```sh
sh mvnw -B -ntp package
node scripts/start-api.mjs
```

启动脚本读取项目根目录的 `.env`，已设置的进程环境变量优先。也可以在 IDE 中给 `com.campus.CampusApplication` 配置相同的环境变量，工作目录选择项目根目录，以便文件统一保存在 `upload/`。

### 3. 启动前端

在另一个终端运行

```sh
cd campus-book-ui
npm ci
npm run dev
```

打开 Vite 输出的本地地址。开发服务器将 `/system`、`/upload` 和 `/ws` 转发至 `http://127.0.0.1:8080`。后端地址变动时，请在启动 Vite 的终端设置 `API_TARGET`。部署静态页面时请同时配置路由回退及 WebSocket 转发，示例见 [Nginx 配置](deploy/nginx.conf)。

### 4. 小程序与测试

- 用微信开发者工具导入 [miniprogram](miniprogram/README.md)。开发配置默认连接本机 `8080` 端口。使用 Compose 时，在模拟器中将 `apiOrigin` 改为 `http://127.0.0.1:8088`。真机测试需使用设备可访问的 HTTPS 地址。
- Maven 的 `package` 包含后端单元测试。单独跑测试可使用 `.\mvnw.cmd test` 或 `sh mvnw test`。
- 在 `campus-book-ui` 目录运行 `node --test tests/chatThread.test.js` 检查会话隔离和历史合并，执行 `npm run build` 生成生产资源。在项目根目录执行 `node --test miniprogram/tests/books.test.js` 检查小程序业务逻辑。

## 代码导读

| 位置 | 主要内容 |
| --- | --- |
| [campus-book-api](campus-book-api/src/main/java/com/campus) | Spring Boot 入口、路由授权、控制器、WebSocket 和事件监听 |
| [campus-book-service](campus-book-service/src/main/java/com/campus/system) | 交易、社区、推荐、角色、缓存、支付和订单超时任务 |
| [campus-book-mapper](campus-book-mapper/src/main) | MyBatis-Plus 数据访问、条件查询与统计 SQL |
| [campus-book-model](campus-book-model/src/main/java/com/campus/system/entity) | 实体、请求对象和展示数据 |
| [campus-book-common](campus-book-common/src/main/java/com/campus/common) | 统一响应、密码校验、JWT 和文件回收 |
| [campus-book-ui](campus-book-ui/src) | Vue 3、Element Plus、Vite、ECharts |
| [database](database) | 空库结构、权限与讨论表、索引、支付表和通用分类 |

**检索与推荐**　书名、作者和 ISBN 可以组合分类、学校、校区等条件筛选。推荐按最近 40 条收藏和 40 条已付订单统计分类偏好，收藏记 1 分，购买记 3 分。没有行为记录时按热度和上架时间排序。ISBN 自动填充依赖 Open Library，未收录的书目可以手动填写。

**缓存与消息**　Redis 缓存首页、热门书籍顺序、未读数和看板统计。列表返回前会复核商品的可见性、库存和价格。私信先保存再推送，订单与互动产生的通知在事务提交后发出。退出、改密或封禁可撤销会话。

**文件与支付**　电子书下载会核验购买记录或管理权限。私信附件按收发关系读取，申诉材料仅供有权限的审核人员查看。模拟支付和支付宝沙箱均用于演示，不处理实际收款、结算和退款。演示请使用虚构资料和有权分享的书籍内容。

## 许可证

本项目源码采用 [MIT 许可证](LICENSE)。第三方依赖及外部书目、封面的使用遵循各自的许可条件。
