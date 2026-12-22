# 项目结构导读（初学者版）

这份文档只回答三个问题：

1. 项目里有哪些目录和文件。
2. 每个文件大概负责什么。
3. 学习时应该先看哪里。

本项目是一个前后端分离的秒杀商城：

```text
浏览器页面
  → seckill-api
  → Redis 预扣库存
  → RabbitMQ 排队
  → seckill-order
  → MySQL 正式保存订单
  → 页面查询订单结果
```

## 一、先认识五个主要目录

| 目录 | 一句话作用 | 可以把它想成 |
| --- | --- | --- |
| `seckill-web` | 前端商城页面 | 顾客看到的柜台 |
| `seckill-api` | 对外 Java 接口，负责登录、预扣库存、发送消息 | 前台接待员 |
| `seckill-order` | 消费消息，在 MySQL 中创建订单 | 后台工作人员 |
| `seckill-common` | 两个 Java 服务共用的数据对象和常量 | 两个工作人员共用的表格 |
| `db` | 数据库表结构和初始数据 | 正式账本的格式 |

其他重要文件：

| 文件 | 作用 |
| --- | --- |
| `README.md` | 完整项目介绍、启动步骤和验证方式 |
| `PROJECT_GUIDE.md` | 当前这份初学者导读 |
| `pom.xml` | Maven 父工程，管理 Java 模块和依赖版本 |
| `docker-compose.yml` | 一键启动 MySQL、Redis、RabbitMQ、Nacos 和前端 Nginx |
| `mvnw`、`mvnw.cmd` | Maven Wrapper，电脑没装 Maven 也能构建项目 |
| `.github/workflows/ci.yml` | GitHub Actions 自动测试和构建 |

## 二、前端 `seckill-web`

### 1. 前端根文件

| 文件 | 作用 |
| --- | --- |
| `package.json` | Vue、Vite、Axios、Pinia 等前端依赖和运行命令 |
| `vite.config.js` | Vite 配置，开发时把 `/api` 代理到 Java 的 `8081` 端口 |
| `index.html` | 浏览器加载前端应用的最外层 HTML |
| `Dockerfile` | 先用 Node 构建前端，再把结果放进 Nginx 镜像 |
| `nginx.conf` | 托管前端文件，反向代理 Java 接口、Swagger 和监控端点 |

### 2. 前端启动和公共代码

| 文件 | 作用 |
| --- | --- |
| `src/main.js` | 创建 Vue 应用，并加载 Pinia 和路由 |
| `src/App.vue` | 最外层页面骨架，包含顶部导航、页面内容和页脚 |
| `src/router/index.js` | 页面地址和登录权限规则，例如 `/orders` 必须登录 |
| `src/styles/base.css` | 全站共用颜色、按钮、卡片和错误提示样式 |
| `src/utils/format.js` | 金额、时间、状态名称、查询编号等格式化工具 |

### 3. 页面文件

`src/views` 下每个文件对应一个实际页面：

| 文件 | 用户看到的页面 | 主要行为 |
| --- | --- | --- |
| `HomeView.vue` | 商城首页 | 显示商品列表、分类、实时库存，进入商品详情 |
| `ProductView.vue` | 商品详情页 | 选择数量并点击抢购，把请求发给 Java |
| `LoginView.vue` | 登录页 | 调用登录接口，保存登录结果 |
| `RegisterView.vue` | 注册页 | 注册新用户并自动登录 |
| `OrdersView.vue` | 我的订单 | 查询当前登录用户的服务端订单 |
| `OrderView.vue` | 订单进度 | 轮询订单结果，支持模拟支付和取消 |
| `AdminView.vue` | 管理员商品后台 | 修改价格、限购、上下架和补货 |

### 4. 前端公共组件

| 文件 | 作用 |
| --- | --- |
| `src/components/AppHeader.vue` | 顶部搜索、分类、登录用户和导航 |
| `src/components/AppFooter.vue` | 商城页脚和服务说明 |
| `src/components/AuthShell.vue` | 登录和注册页共用的左右布局 |
| `src/components/FlowSteps.vue` | 订单处理步骤条 |
| `src/components/ProductVisual.vue` | 商品主视觉图，不需要外部图片 |

### 5. 前端如何调用后端

`src/api` 是前端和后端的通信层：

| 文件 | 作用 |
| --- | --- |
| `src/api/http.js` | 创建 Axios，自动在请求头携带 JWT，统一处理错误 |
| `src/api/auth.js` | 注册、登录、查询当前用户 |
| `src/api/seckill.js` | 商品、下单、订单进度、支付、取消 |
| `src/api/admin.js` | 管理员查询和修改商品 |

`src/stores` 用来保存多个页面都要用的数据：

| 文件 | 作用 |
| --- | --- |
| `src/stores/auth.js` | 保存 JWT 和当前登录用户 |
| `src/stores/orders.js` | 保存当前浏览器发起过的订单请求 |

## 三、Java 接口服务 `seckill-api`

### 1. 启动类和配置

| 文件 | 作用 |
| --- | --- |
| `SeckillApiApplication.java` | API 服务启动入口 |
| `resources/application.yml` | 端口 `8081`、MySQL、Redis、RabbitMQ、Nacos 等连接配置 |

`config` 目录：

| 文件 | 作用 |
| --- | --- |
| `AuthConfig.java` | 创建 BCrypt 密码加密器 |
| `AuthProperties.java` | JWT 密钥和有效期配置 |
| `RabbitConfig.java` | 声明订单交换机、排队队列和死信队列 |
| `RedisScriptConfig.java` | 加载预扣、补偿和待投递恢复 Lua 脚本 |
| `SeckillProperties.java` | 消息确认超时、待投递超时等参数 |

### 2. 对外接口 Controller

Controller 只负责接收 HTTP 请求并返回结果：

| 文件 | 接口内容 |
| --- | --- |
| `SeckillController.java` | 提交抢购、查询订单、订单列表、支付、取消 |
| `SeckillProductController.java` | 查询商品列表和单个商品 |
| `AuthController.java` | 注册、登录、查询当前用户 |
| `AdminController.java` | 管理员查询商品、修改价格/限购/上下架/补货 |
| `ApiExceptionHandler.java` | 把业务异常转换为清晰的 JSON 错误 |

### 3. 核心业务 Service

| 文件 | 关键作用 |
| --- | --- |
| `SeckillOrderApplicationService.java` | **最重要**：串联预扣、发消息、重试投递、查询、支付、取消 |
| `ReservationRedisService.java` | 调用 Redis Lua，执行库存预扣、补偿和状态查询 |
| `MessagePublisher.java` | 向 RabbitMQ 发送消息，并等待 Publisher Confirm |
| `ReservationRecoveryJob.java` | 定时重投“结果未知、尚未确认”的抢购消息 |
| `SkuQueryService.java` | 从 Redis 读取商品展示信息和实时库存 |
| `AuthService.java` | 注册、登录和用户角色查询，数据访问使用 MyBatis-Plus |
| `AdminSkuService.java` | 管理员修改商品，并同步更新 MySQL 和 Redis |

辅助对象：

| 文件 | 作用 |
| --- | --- |
| `ReservationResult.java` | `reserve.lua` 返回结果的解析对象 |
| `PublishOutcome.java` | 表示 MQ 发送成功、明确拒绝或结果未知 |

### 4. 登录与权限 Security

| 文件 | 作用 |
| --- | --- |
| `JwtService.java` | 生成 JWT，并解析 JWT 中的用户信息 |
| `JwtAuthenticationFilter.java` | 拦截请求，解析 `Authorization: Bearer ...` |
| `AuthUser.java` | 当前登录用户对象，包含 ID、用户名、显示名和角色 |
| `AuthContext.java` | 请求上下文中保存登录用户的属性名 |

简单流程：

```text
登录成功
→ JwtService 生成 Token
→ 浏览器以后请求时携带 Token
→ JwtAuthenticationFilter 校验 Token
→ Controller 获取当前用户
```

### 5. MyBatis-Plus 数据访问

`entity` 是数据库表的 Java 对象，`mapper` 是对数据库的操作接口。

| 文件 | 对应内容 |
| --- | --- |
| `entity/UserEntity.java` | `t_user` 用户表 |
| `entity/UserRoleEntity.java` | `t_user_role` 角色表 |
| `entity/SeckillSkuEntity.java` | `t_seckill_sku` 商品库存表 |
| `mapper/AuthMapper.java` | 用户账号和角色联表查询 |
| `mapper/UserRoleMapper.java` | 用户角色通用 CRUD |
| `mapper/AdminSkuMapper.java` | 管理员锁定商品、修改配置和补货 SQL |
| `mapper/row/UserAccountRow.java` | 登录查询的临时结果对象 |

普通增删改查使用 `BaseMapper`；带事务和并发要求的 SQL 写在 Mapper 注解中。

### 6. 服务间调用

| 文件 | 作用 |
| --- | --- |
| `client/OrderClient.java` | OpenFeign 客户端，通过 Nacos 找到 `seckill-order` |

API 服务不直接操作订单表，而是调用订单服务的内部接口。

### 7. Redis Lua 脚本

| 文件 | 作用 |
| --- | --- |
| `resources/lua/reserve.lua` | 一次完成查重、限购、库存判断、扣库存和状态写入 |
| `resources/lua/compensate.lua` | MQ 明确发送失败时，回滚仍为 `PENDING` 的 Redis 预扣 |
| `resources/lua/claim_pending.lua` | 定时任务领取一条到期消息，避免多个实例重复投递 |

### 8. API 服务的测试

| 文件 | 测试内容 |
| --- | --- |
| `ReservationRedisServiceTest.java` | 使用真实内嵌 Redis 测试 Lua 预扣、幂等和补偿 |
| `JwtServiceTest.java` | 测试 JWT 生成和解析 |

## 四、订单服务 `seckill-order`

### 1. 启动入口

| 文件 | 作用 |
| --- | --- |
| `SeckillOrderApplication.java` | 订单服务启动入口，端口 `8082` |
| `resources/application.yml` | MySQL、Redis、RabbitMQ、Nacos、超时和定时任务配置 |

### 2. MQ 监听器

| 文件 | 作用 |
| --- | --- |
| `mq/OrderMessageListener.java` | 接收正常订单队列消息 |
| `mq/DeadLetterListener.java` | 接收多次重试仍失败的死信消息 |

### 3. 核心业务 Service

| 文件 | 关键作用 |
| --- | --- |
| `OrderMessageWorker.java` | 消费入口：切换 Redis 状态，调用数据库事务，再标记成功 |
| `OrderPersistenceService.java` | **最重要**：一个事务中插入订单、扣库存、写流水 |
| `DeadLetterRecoveryService.java` | 先查 MySQL，再决定恢复成功状态或补偿 Redis |
| `StockCacheInitializer.java` | 服务启动时，从 MySQL 初始化 Redis 商品、库存和用户已购数量 |
| `OrderRedisService.java` | 调用订单服务的 Lua：开始处理、标记成功、补偿、取消释放 |
| `OrderLifecycleService.java` | 支付、取消订单的 MySQL 事务 |
| `OrderCacheSyncService.java` | 读取缓存任务表，把取消结果幂等同步到 Redis |
| `OrderLifecycleJobs.java` | 定时关闭超时订单，并同步取消后的缓存任务 |

辅助对象：

| 文件 | 作用 |
| --- | --- |
| `OrderResult.java` | 返回订单号和是否已存在 |
| `LifecycleOutcome.java` | 返回支付/取消操作结果 |

### 4. MyBatis-Plus 数据访问

`entity` 目录：

| 文件 | 对应表 |
| --- | --- |
| `SeckillSkuEntity.java` | `t_seckill_sku` |
| `SeckillOrderEntity.java` | `t_seckill_order` |
| `StockLedgerEntity.java` | `t_stock_ledger` |
| `OrderCacheTaskEntity.java` | `t_order_cache_task` |

`mapper` 目录：

| 文件 | 作用 |
| --- | --- |
| `SeckillSkuMapper.java` | 商品联表初始化、锁定读、原子扣减/恢复/结算库存 |
| `SeckillOrderMapper.java` | 订单查询、锁定读、列表、取消、支付、超时查询 |
| `StockLedgerMapper.java` | 库存流水通用插入 |
| `OrderCacheTaskMapper.java` | 缓存任务插入、查询、完成和重试次数更新 |

`repository` 目录：

| 文件 | 作用 |
| --- | --- |
| `OrderRepository.java` | 对 Service 提供统一数据方法，内部调用 MyBatis-Plus Mapper |
| `StoredOrder.java` | 事务中使用的订单简要数据 |
| `SkuRow.java` | 被锁定商品的简要数据 |
| `CacheSkuRow.java` | 启动时写入 Redis 的商品完整数据 |
| `CancelCacheTask.java` | 待同步的取消缓存任务 |
| `UserOrderTotal.java` | 用户在某商品上的已购数量 |

### 5. 内部接口

| 文件 | 作用 |
| --- | --- |
| `controller/InternalOrderController.java` | 供 `seckill-api` 查询订单、列表、支付和取消 |

这个接口是给另一个微服务调用的，不是给浏览器直接调用的。

### 6. MQ 和 Redis 配置

| 文件 | 作用 |
| --- | --- |
| `config/RabbitConfig.java` | 声明队列、监听并发数、重试次数、死信处理 |
| `config/RedisScriptConfig.java` | 加载订单服务使用的 Lua 脚本 |

订单服务 Lua：

| 文件 | 作用 |
| --- | --- |
| `begin_processing.lua` | 把请求改为 `PROCESSING`，拦截已完成/已补偿消息 |
| `mark_created.lua` | 数据库成功后改为 `ORDER_CREATED` |
| `compensate_order.lua` | 死信确认数据库无订单后，恢复 Redis 库存 |
| `release_cancelled.lua` | 取消订单后幂等恢复库存和限购额度 |

### 7. 订单服务测试

| 文件 | 测试内容 |
| --- | --- |
| `OrderPersistenceServiceTest.java` | 重复消息、数据库限购、库存耗尽时事务回滚 |
| `OrderLifecycleServiceTest.java` | 支付、取消、库存恢复、缓存任务生成 |
| `OrderRedisServiceTest.java` | Redis 状态流转、取消库存只释放一次 |
| `TestMybatisApplication.java` | 测试用最小启动类，加载 MyBatis-Plus |
| `resources/test-schema.sql` | 测试用 H2 表结构 |

## 五、公共模块 `seckill-common`

两个 Java 服务都依赖这个模块，避免各自定义一套不同协议。

| 文件 | 作用 |
| --- | --- |
| `SeckillKeys.java` | 统一生成 Redis key 名称 |
| `SeckillState.java` | 统一订单请求状态：`PENDING`、`PROCESSING`、`ORDER_CREATED` 等 |
| `mq/SeckillMq.java` | 统一交换机、队列和路由键名称 |
| `mq/SeckillOrderMessage.java` | RabbitMQ 消息内容 |
| `api/ApiResponse.java` | 统一接口返回格式 `{code, message, data}` |
| `dto/*.java` | 登录、注册、商品、下单、订单状态、管理员修改等请求响应对象 |

## 六、数据库 `db`

| 文件 | 作用 |
| --- | --- |
| `db/schema.sql` | 创建用户、角色、商品详情、商品库存、订单、流水、缓存任务表 |
| `db/data.sql` | 初始化 3 个商品和普通用户/管理员账号 |

核心表：

| 表 | 作用 |
| --- | --- |
| `t_user`、`t_user_role` | 登录用户与角色 |
| `t_seckill_sku` | 商品价格、库存和限购 |
| `t_seckill_product_detail` | 商品分类、副标题、原价、前端展示信息 |
| `t_seckill_order` | 正式订单，`request_id` 唯一 |
| `t_stock_ledger` | 库存变化流水 |
| `t_order_cache_task` | 取消订单后待同步 Redis 的任务 |

## 七、测试和部署文件

| 文件 | 作用 |
| --- | --- |
| `scripts/smoke_test.py` | 注册多个测试用户并并发抢购，验证防超卖和幂等 |
| `scripts/load_test.js` | k6 阶梯压测脚本 |
| `docker-compose.yml` | 启动 MySQL、Redis、RabbitMQ、Nacos、Nginx 前端 |
| `.github/workflows/ci.yml` | 自动运行 Java 10 个测试并构建前端 |

## 八、一次抢购对应哪些文件

```text
1. 用户点击抢购
   → seckill-web/src/views/ProductView.vue

2. 前端调用下单接口
   → seckill-web/src/api/seckill.js

3. Java 接收请求
   → seckill-api/.../controller/SeckillController.java

4. 串联下单业务
   → seckill-api/.../service/SeckillOrderApplicationService.java

5. Redis 原子预扣
   → seckill-api/.../service/ReservationRedisService.java
   → seckill-api/src/main/resources/lua/reserve.lua

6. 发送 RabbitMQ 消息
   → seckill-api/.../service/MessagePublisher.java

7. 订单服务消费消息
   → seckill-order/.../mq/OrderMessageListener.java
   → seckill-order/.../service/OrderMessageWorker.java

8. MySQL 事务创建订单
   → seckill-order/.../service/OrderPersistenceService.java
   → seckill-order/.../repository/OrderRepository.java
   → seckill-order/.../mapper/SeckillOrderMapper.java
   → seckill-order/.../mapper/SeckillSkuMapper.java

9. 数据库成功后修改 Redis 状态
   → seckill-order/.../service/OrderRedisService.java
   → seckill-order/src/main/resources/lua/mark_created.lua

10. 页面轮询并显示成功
    → seckill-web/src/views/OrderView.vue
```

## 九、建议的阅读顺序

不要按文件名字母顺序看，按数据流看：

1. `db/schema.sql`
2. `seckill-web/src/views/ProductView.vue`
3. `seckill-api/.../controller/SeckillController.java`
4. `seckill-api/.../service/SeckillOrderApplicationService.java`
5. `seckill-api/src/main/resources/lua/reserve.lua`
6. `seckill-api/.../service/MessagePublisher.java`
7. `seckill-order/.../service/OrderMessageWorker.java`
8. `seckill-order/.../service/OrderPersistenceService.java`
9. `seckill-order/.../repository/OrderRepository.java`
10. `seckill-order/.../mapper/SeckillSkuMapper.java`
11. `seckill-web/src/views/OrderView.vue`

第一遍只需要知道“谁调用谁”，第二遍再看 SQL、事务、Lua 和异常补偿。

