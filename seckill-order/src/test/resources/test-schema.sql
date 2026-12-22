DROP TABLE IF EXISTS t_stock_ledger;
DROP TABLE IF EXISTS t_order_cache_task;
DROP TABLE IF EXISTS t_seckill_order;
DROP TABLE IF EXISTS t_seckill_sku;

CREATE TABLE t_seckill_sku (
    sku_id          BIGINT       NOT NULL PRIMARY KEY,
    product_name    VARCHAR(128) NOT NULL,
    price           DECIMAL(10, 2) NOT NULL,
    total_stock     INT          NOT NULL,
    available_stock INT          NOT NULL,
    reserved_stock  INT          NOT NULL DEFAULT 0,
    per_user_limit  INT          NOT NULL,
    enabled         TINYINT      NOT NULL DEFAULT 1
);

CREATE TABLE t_seckill_order (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no    VARCHAR(32)  NOT NULL UNIQUE,
    request_id  VARCHAR(64)  NOT NULL UNIQUE,
    user_id     BIGINT       NOT NULL,
    sku_id      BIGINT       NOT NULL,
    quantity    INT          NOT NULL,
    amount      DECIMAL(12, 2) NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_sku_test FOREIGN KEY (sku_id) REFERENCES t_seckill_sku (sku_id)
);

CREATE TABLE t_stock_ledger (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id   VARCHAR(64) NOT NULL,
    order_no     VARCHAR(32) NOT NULL,
    sku_id       BIGINT      NOT NULL,
    user_id      BIGINT      NOT NULL,
    quantity     INT         NOT NULL,
    stock_change INT         NOT NULL,
    biz_type     VARCHAR(32) NOT NULL,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ledger_test UNIQUE (request_id, biz_type)
);

CREATE TABLE t_order_cache_task (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_type   VARCHAR(32) NOT NULL,
    request_id  VARCHAR(64) NOT NULL,
    order_no    VARCHAR(32) NOT NULL,
    sku_id      BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,
    quantity    INT         NOT NULL,
    status      VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    retry_count INT         NOT NULL DEFAULT 0,
    CONSTRAINT uk_cache_task_test UNIQUE (task_type, request_id)
);

