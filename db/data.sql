SET NAMES utf8mb4;

USE seckill_demo;

INSERT INTO t_seckill_sku
    (sku_id, product_name, price, total_stock, available_stock, reserved_stock, per_user_limit, enabled)
VALUES
    (1001, '星光降噪蓝牙耳机 Pro', 299.00, 10, 10, 0, 1, 1),
    (1002, '山野手冲咖啡礼盒', 129.00, 20, 20, 0, 2, 1),
    (1003, '轻盈通勤托特包', 259.00, 15, 15, 0, 1, 1)
ON DUPLICATE KEY UPDATE
    product_name = VALUES(product_name),
    price = VALUES(price),
    per_user_limit = VALUES(per_user_limit);

INSERT INTO t_seckill_product_detail
    (sku_id, category, subtitle, original_price, image_code, accent_color, tag)
VALUES
    (1001, '数码好物', '40 小时续航 · 自适应主动降噪 · 空间音频', 499.00, 'audio', '#ff6b4a', '今日爆款'),
    (1002, '品质生活', '甄选三大产区咖啡豆 · 手冲壶与滤杯完整套装', 199.00, 'coffee', '#c98946', '限量礼盒'),
    (1003, '时尚穿搭', '轻量防泼水面料 · 通勤笔记本收纳 · 两用肩带', 399.00, 'bag', '#426b5a', '人气新品')
ON DUPLICATE KEY UPDATE
    category = VALUES(category),
    subtitle = VALUES(subtitle),
    original_price = VALUES(original_price),
    image_code = VALUES(image_code),
    accent_color = VALUES(accent_color),
    tag = VALUES(tag);

INSERT IGNORE INTO t_user (username, password_hash, display_name)
VALUES ('demo', '$2b$10$voXrSj13tz8R6EmsP1jAwOu/2HDlWZRDD1UTq8xvxdfwH5s/woz5y', '演示用户');

INSERT IGNORE INTO t_user (username, password_hash, display_name)
VALUES ('admin', '$2b$10$BiMOGBv3UXGJkTm8B8Oz/u4ooUN/gGYFv3pE/iXI8Y7yodB0dd8Cq', '商城管理员');

INSERT INTO t_user_role (user_id, role)
SELECT id, CASE WHEN username = 'admin' THEN 'ADMIN' ELSE 'USER' END
FROM t_user
WHERE username IN ('demo', 'admin')
ON DUPLICATE KEY UPDATE role = VALUES(role);

