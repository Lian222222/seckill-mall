package com.example.seckill.order.service;

import com.example.seckill.order.TestMybatisApplication;
import com.example.seckill.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = TestMybatisApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:lifecycle;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:test-schema.sql",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.data.redis.repositories.enabled=false"
})
@Import({OrderLifecycleService.class, OrderRepository.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderLifecycleServiceTest {

    @Autowired
    private OrderLifecycleService lifecycleService;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM t_order_cache_task");
        jdbc.update("DELETE FROM t_stock_ledger");
        jdbc.update("DELETE FROM t_seckill_order");
        jdbc.update("DELETE FROM t_seckill_sku");
        jdbc.update(
                "INSERT INTO t_seckill_sku " +
                        "(sku_id, product_name, price, total_stock, available_stock, reserved_stock, per_user_limit, enabled) " +
                        "VALUES (1001, 'test', 99.00, 10, 8, 2, 2, 1)"
        );
        jdbc.update(
                "INSERT INTO t_seckill_order " +
                        "(order_no, request_id, user_id, sku_id, quantity, amount, status) " +
                        "VALUES ('SK-1', 'req-1', 7, 1001, 2, 198.00, 'CREATED')"
        );
    }

    @Test
    void cancelRestoresSqlStockAndCreatesOneCacheOutboxTask() {
        LifecycleOutcome first = lifecycleService.cancel("req-1", 7L);
        LifecycleOutcome duplicate = lifecycleService.cancel("req-1", 7L);

        assertThat(first.orderStatus()).isEqualTo("CANCELLED");
        assertThat(duplicate.orderStatus()).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject(
                "SELECT status FROM t_seckill_order WHERE request_id = 'req-1'", String.class
        )).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject(
                "SELECT available_stock FROM t_seckill_sku WHERE sku_id = 1001", Integer.class
        )).isEqualTo(10);
        assertThat(jdbc.queryForObject(
                "SELECT reserved_stock FROM t_seckill_sku WHERE sku_id = 1001", Integer.class
        )).isZero();
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM t_order_cache_task WHERE request_id = 'req-1'", Integer.class
        )).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM t_stock_ledger WHERE request_id = 'req-1' AND biz_type = 'ORDER_CANCEL'",
                Integer.class
        )).isEqualTo(1);
    }

    @Test
    void paidOrderSettlesReservedStockAndCannotBeCancelled() {
        LifecycleOutcome paid = lifecycleService.pay("req-1", 7L);

        assertThat(paid.orderStatus()).isEqualTo("PAID");
        assertThat(jdbc.queryForObject(
                "SELECT available_stock FROM t_seckill_sku WHERE sku_id = 1001", Integer.class
        )).isEqualTo(8);
        assertThat(jdbc.queryForObject(
                "SELECT reserved_stock FROM t_seckill_sku WHERE sku_id = 1001", Integer.class
        )).isZero();
        assertThat(lifecycleService.cancel("req-1", 7L).code()).isEqualTo(409);
    }
}
