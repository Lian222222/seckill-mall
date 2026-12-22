SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS seckill_demo
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE seckill_demo;

CREATE TABLE IF NOT EXISTS t_user (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username      VARCHAR(24)     NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt 密码摘要',
    display_name  VARCHAR(30)     NOT NULL COMMENT '页面显示昵称',
    created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB COMMENT = '商城用户';

CREATE TABLE IF NOT EXISTS t_user_role (
    user_id BIGINT UNSIGNED NOT NULL,
    role    VARCHAR(20)     NOT NULL DEFAULT 'USER',
    PRIMARY KEY (user_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES t_user (id)
) ENGINE = InnoDB COMMENT = '用户角色：USER 或 ADMIN';

CREATE TABLE IF NOT EXISTS t_seckill_sku (
    sku_id           BIGINT UNSIGNED NOT NULL COMMENT '商品 SKU 编号',
    product_name     VARCHAR(128)    NOT NULL COMMENT '商品名称',
    price            DECIMAL(10, 2)  NOT NULL COMMENT '秒杀价，以数据库为准',
    total_stock      INT UNSIGNED    NOT NULL COMMENT '活动总库存',
    available_stock  INT UNSIGNED    NOT NULL COMMENT '数据库可用库存',
    reserved_stock   INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '已生成订单而预扣的库存',
    per_user_limit   INT UNSIGNED    NOT NULL COMMENT '每人限购数量',
    enabled          TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '1 开启，0 关闭',
    created_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (sku_id),
    CONSTRAINT ck_seckill_sku_stock
        CHECK (available_stock + reserved_stock <= total_stock)
) ENGINE = InnoDB COMMENT = '秒杀 SKU 与持久化库存';

CREATE TABLE IF NOT EXISTS t_seckill_product_detail (
    sku_id          BIGINT UNSIGNED NOT NULL,
    category        VARCHAR(32)     NOT NULL COMMENT '商品分类',
    subtitle        VARCHAR(200)    NOT NULL COMMENT '商品卖点副标题',
    original_price  DECIMAL(10, 2)  NOT NULL COMMENT '划线原价',
    image_code      VARCHAR(32)     NOT NULL COMMENT '前端商品主视觉类型',
    accent_color    VARCHAR(16)     NOT NULL COMMENT '前端主题色',
    tag             VARCHAR(32)     NOT NULL COMMENT '商品标签',
    PRIMARY KEY (sku_id),
    KEY idx_detail_category (category),
    CONSTRAINT fk_detail_sku FOREIGN KEY (sku_id) REFERENCES t_seckill_sku (sku_id)
) ENGINE = InnoDB COMMENT = '商品展示详情';

CREATE TABLE IF NOT EXISTS t_seckill_order (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_no     VARCHAR(32)     NOT NULL COMMENT '由 requestId 确定性生成',
    request_id   VARCHAR(64)     NOT NULL COMMENT 'HTTP/消息/数据库共用的幂等键',
    user_id      BIGINT UNSIGNED NOT NULL,
    sku_id       BIGINT UNSIGNED NOT NULL,
    quantity     INT UNSIGNED    NOT NULL,
    amount       DECIMAL(12, 2)  NOT NULL,
    status       VARCHAR(20)     NOT NULL DEFAULT 'CREATED',
    created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_request_id (request_id),
    KEY idx_user_sku (user_id, sku_id),
    KEY idx_sku_status (sku_id, status),
    CONSTRAINT fk_order_sku FOREIGN KEY (sku_id) REFERENCES t_seckill_sku (sku_id)
) ENGINE = InnoDB COMMENT = '秒杀订单，request_id 唯一约束是最终幂等防线';

CREATE TABLE IF NOT EXISTS t_stock_ledger (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    request_id   VARCHAR(64)     NOT NULL,
    order_no     VARCHAR(32)     NOT NULL,
    sku_id       BIGINT UNSIGNED NOT NULL,
    user_id      BIGINT UNSIGNED NOT NULL,
    quantity     INT UNSIGNED    NOT NULL,
    stock_change INT             NOT NULL COMMENT '创建订单时为负数',
    biz_type     VARCHAR(32)     NOT NULL COMMENT 'ORDER_CREATE',
    created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_ledger_request_biz (request_id, biz_type),
    KEY idx_ledger_sku (sku_id, created_at)
) ENGINE = InnoDB COMMENT = '库存变更流水，与订单、库存更新处于同一本地事务';

CREATE TABLE IF NOT EXISTS t_order_cache_task (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    task_type   VARCHAR(32)     NOT NULL COMMENT 'CANCEL_RELEASE',
    request_id  VARCHAR(64)     NOT NULL,
    order_no    VARCHAR(32)     NOT NULL,
    sku_id      BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    quantity    INT UNSIGNED    NOT NULL,
    status      VARCHAR(16)     NOT NULL DEFAULT 'PENDING',
    retry_count INT             NOT NULL DEFAULT 0,
    created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_cache_task_type_request (task_type, request_id),
    KEY idx_cache_task_status (status, id)
) ENGINE = InnoDB COMMENT = '事务性缓存同步任务，记录提交后需要完成的 Redis 动作';

