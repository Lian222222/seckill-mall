# 拾光优选：mall-swarm 秒杀链路全栈复现

这是一个从 [`macrozheng/mall-swarm`](https://github.com/macrozheng/mall-swarm) 秒杀、库存锁定和 RabbitMQ 思路抽取出来的全栈教学项目。它不是完整商城，但已经具备正常前后端分离网站的主要体验：

- 白底电商商城前端：首页、分类筛选、商品详情、登录注册、我的订单、订单进度。
- 真实账号体系：MySQL 用户表、BCrypt 密码摘要、JWT 登录态、登录用户独立限购。
- 角色权限与管理员后台：管理员调整秒杀价、限购、上下架和补货。
- 3 个秒杀商品：蓝牙耳机、咖啡礼盒、通勤托特包，各有不同价格、库存和限购数量。
- 核心高并发链路：Redis Lua 预扣、RabbitMQ 异步削峰、MySQL 原子落单、幂等与死信补偿。
- MyBatis-Plus 数据访问：实体映射、`BaseMapper` 通用 CRUD、LambdaQuery 条件查询，以及库存原子扣减、锁定读和状态流转等自定义 Mapper SQL。
- 订单闭环：模拟支付、主动取消、超时关闭、库存释放和事务性缓存同步任务。
- Spring Cloud：Nacos 注册发现、OpenFeign 服务间调用。
- 工程化：OpenAPI、Prometheus 指标、GitHub Actions、并发验收和 k6 压测脚本。

参考基线为 mall-swarm commit `04c442fe318356bae4445a109dde7af297ce1e84`，Apache License 2.0，说明见 [NOTICE.md](NOTICE.md)。

## 1. 系统结构

```text
浏览器（Vue 3 + Pinia + Vue Router）
   │  经 Nginx 或 Vite 代理 /api
   ▼
seckill-api（Spring Boot）
   ├── 注册/登录、JWT 鉴权、用户身份解析
   ├── 商品列表和实时库存查询
   ├── Redis Lua 原子预扣
   └── RabbitMQ 可靠投递
          │
          ▼
seckill-order（Spring Boot）
   ├── RabbitMQ 消费与自动重试
   ├── MySQL 事务创建订单、扣库存、写流水
   └── 死信判定与 Redis 补偿
```

模块：

| 模块 | 作用 |
| --- | --- |
| [seckill-web](seckill-web) | Vue 3 + Vite 电商前端，Nginx 容器对外提供 8080 端口 |
| [seckill-api](seckill-api) | API 入口、账号认证、Redis 预扣、MQ 发送、订单查询 |
| [seckill-order](seckill-order) | MQ 消费、MySQL 事务落单、库存扣减、死信恢复 |
| [seckill-common](seckill-common) | DTO、消息协议、Redis key 与状态常量 |
| [db/schema.sql](db/schema.sql) | 用户、商品、商品详情、订单、库存、流水表 |
| [db/data.sql](db/data.sql) | 3 个商品和演示账号 |
| [scripts/smoke_test.py](scripts/smoke_test.py) | 注册 50 个用户并并发抢购、验证防超卖与幂等 |

## 2. 已实现功能

### 商城前端

- 首页：白底电商风格、3 商品卡片、分类与关键词筛选、实时库存和已抢进度。
- 商品详情：价格、划线原价、折扣、库存、限购、数量选择和抢购按钮。
- 登录注册：普通用户注册、登录、退出、JWT 过期处理。
- 我的订单：从服务端读取当前登录用户的订单，支持分类和关键词筛选。
- 订单进度：展示请求受理、Redis 预扣、MQ 削峰、MySQL 落单全过程。
- 安全重试：网络超时后保留 payload，使用同一 `requestId` 重试，避免重复订单。
- 订单详情：待支付订单可以模拟支付或取消，页面显示待支付、已支付、已取消状态。
- 管理员后台：`/admin` 页面调整商品价格、限购、上下架和补货。

### 登录与用户隔离

- 注册密码使用 BCrypt 保存，数据库不存明文。
- 登录成功返回 JWT，后续接口通过 `Authorization: Bearer <token>` 鉴权。
- 下单用户编号从 JWT 解析，不再信任客户端传入的 `userId`。
- 查询订单时校验订单归属，用户不能查看他人的请求结果。
- 每个登录用户独立计算限购数量。

演示账号：

- 普通用户：`demo / demo123456`
- 管理员：`admin / admin123456`

也可以直接在页面注册新账号，新注册用户默认角色为 `USER`。

### 订单生命周期与缓存一致性

- 待支付订单可以模拟支付：订单状态变为 `PAID`，`reserved_stock` 扣减为已售库存。
- 用户主动取消：订单状态变为 `CANCELLED`，MySQL 在同一事务中恢复库存、写 `ORDER_CANCEL` 流水并插入 `t_order_cache_task`。
- 未支付订单超时关闭，定时任务复用同一取消逻辑；演示默认 24 小时，可用 `ORDER_TIMEOUT_MINUTES=30` 改为 30 分钟。
- `OrderCacheSyncService` 定时读取事务性任务表，Redis 释放成功后任务才标记 `DONE`；失败可重试且 Redis Lua 释放是幂等的。

### 秒杀与一致性

- Redis Lua：查重、限购、库存判断、库存扣减、保存请求归属和待投递消息一次执行。
- RabbitMQ：持久化队列、Publisher Confirm、消费失败重试 3 次、死信队列。
- MySQL：订单、库存、库存流水处于同一个事务。
- 防超卖：Redis 原子预扣，加上 MySQL `available_stock >= ?` 条件更新兜底。
- 幂等：`requestId` 贯穿 HTTP、消息和数据库唯一索引，订单号确定性生成。
- 最终一致：
  - Broker 明确拒绝时回滚仍为 `PENDING` 的 Redis 预扣；
  - 确认超时保留待投递 payload，由定时任务重投；
  - 消费重试耗尽进入死信队列；
  - 死信流程先查 MySQL，已落单则恢复成功，否则回滚 Redis 预扣；
  - 服务启动时从 MySQL 恢复 Redis 库存和已购数量。

## 3. 核心代码阅读顺序

1. [HomeView.vue](seckill-web/src/views/HomeView.vue)：商城首页和实时库存。
2. [ProductView.vue](seckill-web/src/views/ProductView.vue)：商品详情和抢购。
3. [AuthController.java](seckill-api/src/main/java/com/example/seckill/api/controller/AuthController.java)：注册和登录接口。
4. [JwtAuthenticationFilter.java](seckill-api/src/main/java/com/example/seckill/api/security/JwtAuthenticationFilter.java)：JWT 鉴权。
5. [reserve.lua](seckill-api/src/main/resources/lua/reserve.lua)：Redis 原子预扣。
6. [SeckillOrderApplicationService.java](seckill-api/src/main/java/com/example/seckill/api/service/SeckillOrderApplicationService.java)：提交、投递、查询和重试。
7. [OrderMessageWorker.java](seckill-order/src/main/java/com/example/seckill/order/service/OrderMessageWorker.java)：消费入口。
8. [OrderPersistenceService.java](seckill-order/src/main/java/com/example/seckill/order/service/OrderPersistenceService.java)：MySQL 事务。
9. [DeadLetterRecoveryService.java](seckill-order/src/main/java/com/example/seckill/order/service/DeadLetterRecoveryService.java)：失败判定和补偿。

## 4. 数据库

完整结构见 [schema.sql](db/schema.sql)：

| 表 | 用途 |
| --- | --- |
| `t_user` | 登录账号、BCrypt 密码摘要、显示昵称 |
| `t_user_role` | 用户角色：`USER`、`ADMIN` |
| `t_seckill_sku` | 商品名称、秒杀价、总库存、可用库存、每人限购 |
| `t_seckill_product_detail` | 分类、副标题、划线原价、主视觉类型和标签 |
| `t_seckill_order` | 最终订单，`request_id` 和 `order_no` 唯一 |
| `t_stock_ledger` | 每次库存扣减流水，与订单和库存同事务 |
| `t_order_cache_task` | 取消订单后的 Redis 释放任务，保证数据库提交后最终同步 |

当前演示商品：

| SKU | 商品 | 秒杀价 | 原价 | 库存 | 每人限购 |
| --- | --- | ---: | ---: | ---: | ---: |
| 1001 | 星光降噪蓝牙耳机 Pro | ¥299 | ¥499 | 10 | 1 |
| 1002 | 山野手冲咖啡礼盒 | ¥129 | ¥199 | 20 | 2 |
| 1003 | 轻盈通勤托特包 | ¥259 | ¥399 | 15 | 1 |

`db/data.sql` 已验证可重复执行，不会覆盖已有订单或把已售库存重置。

## 5. 启动项目

环境：JDK 17+、Docker Desktop、Node.js 20+（仅本地前端开发需要）。

### 5.1 启动 Docker 服务

在项目根目录执行：

```powershell
cd D:\Myproject-mall
docker compose up -d --build
docker compose ps
```

包含 MySQL（宿主机 `13306`）、Redis（`6379`）、RabbitMQ（`5672`，管理页 `15672`）、Nacos（`8848`）和前端 Nginx（`8080`）。

如果已有旧数据卷但缺新表，执行一次：

```powershell
Get-Content db\schema.sql -Raw | docker compose exec -T mysql mysql --default-character-set=utf8mb4 -uroot -proot
Get-Content db\data.sql -Raw | docker compose exec -T mysql mysql --default-character-set=utf8mb4 -uroot -proot
```

### 5.2 编译后端

```powershell
.\mvnw.cmd clean package
```

预期 10 个后端测试通过，并生成两个可执行 JAR。

### 5.3 启动两个 Java 服务

先启动消费端：

```powershell
java -jar D:\Myproject-mall\seckill-order\target\seckill-order-1.0.0.jar
```

再启动 API：

```powershell
java -jar D:\Myproject-mall\seckill-api\target\seckill-api-1.0.0.jar
```

两个窗口都出现 `Started` 后，浏览器访问：

```text
http://127.0.0.1:8080
```

### 5.4 前端热更新开发

```powershell
cd D:\Myproject-mall\seckill-web
npm install
npm run dev
```

打开 `http://127.0.0.1:5173`。Vite 会把 `/api` 代理到 `127.0.0.1:8081`。

### 5.5 接口文档与监控

- Swagger UI：`http://127.0.0.1:8080/swagger-ui/index.html`
- OpenAPI JSON：`http://127.0.0.1:8080/v3/api-docs`
- API Prometheus：`http://127.0.0.1:8081/actuator/prometheus`
- 订单服务 Prometheus：`http://127.0.0.1:8082/actuator/prometheus`
- RabbitMQ 管理台：`http://127.0.0.1:15672`，账号密码 `seckill / seckill`
- Nacos 控制台：`http://127.0.0.1:8848/nacos`

## 6. 使用流程

1. 首页浏览三个秒杀商品，按分类或关键词筛选。
2. 进入商品详情，查看实时库存、原价和限购规则。
3. 未登录时点击抢购会跳到登录页；可注册账号或使用 `demo / demo123456`。
4. 登录后提交抢购，页面进入订单进度并自动轮询。
5. 成功后显示订单号、金额和商品信息。
6. 在“我的订单”中查看当前账号保存在 MySQL 的订单。
7. 待支付订单可以在订单详情页模拟支付或取消。
8. 使用 `admin / admin123456` 登录后，顶部会显示“商品管理”，可调整价格、限购、上下架和补货。

## 7. 并发验收

先确保商品 `1002` 库存为初始值 20，然后执行：

```powershell
python scripts\smoke_test.py
```

脚本会注册 50 个独立测试用户，再由这 50 个登录用户并发抢 20 件库存，并重放同一个 `requestId` 10 次。预期 20 个成功、30 个售罄、0 个其他错误、20 个唯一订单。

安装 k6 后还可以执行阶梯压测：

```powershell
k6 run -e BASE_URL=http://127.0.0.1:8080 -e SKU_ID=1002 -e USERS=50 scripts\load_test.js
```

GitHub Actions 配置在 [.github/workflows/ci.yml](.github/workflows/ci.yml)，推送仓库后会分别执行后端测试打包和前端生产构建。

## 8. 边界说明

当前仍是秒杀核心演示商城，不是可接入真实资金的支付系统。“模拟支付”只改变订单和库存结算状态；购物车、收货地址、真实支付渠道、退款、网关鉴权和分布式追踪尚未实现。生产化还需要接入 API Gateway、Sentinel 限流熔断、全链路追踪、告警规则、库存对账和库存分片。
