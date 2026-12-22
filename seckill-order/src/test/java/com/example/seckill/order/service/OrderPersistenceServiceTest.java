package com.example.seckill.order.service;

import com.example.seckill.common.mq.SeckillOrderMessage;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = TestMybatisApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:seckill;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:test-schema.sql",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.data.redis.repositories.enabled=false"
})
@Import({OrderPersistenceService.class, OrderRepository.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderPersistenceServiceTest {

    @Autowired
    private OrderPersistenceService service;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM t_stock_ledger");
        jdbc.update("DELETE FROM t_seckill_order");
        jdbc.update("DELETE FROM t_seckill_sku");
        jdbc.update(
                "INSERT INTO t_seckill_sku " +
                        "(sku_id, product_name, price, total_stock, available_stock, reserved_stock, per_user_limit, enabled) " +
                        "VALUES (1001, 'test', 99.00, 2, 2, 0, 1, 1)"
        );
    }

    @Test
    void duplicateMessageCreatesOneOrderAndDeductsStockOnce() {
        SeckillOrderMessage message = message("req-1", "SK-1", 1L, 1);

        OrderResult first = service.createOrGet(message);
        OrderResult duplicate = service.createOrGet(message);

        assertThat(first.existing()).isFalse();
        assertThat(duplicate.existing()).isTrue();
        assertThat(duplicate.orderNo()).isEqualTo("SK-1");
        assertThat(count("t_seckill_order")).isEqualTo(1);
        assertThat(count("t_stock_ledger")).isEqualTo(1);
        assertThat(availableStock()).isEqualTo(1);
        assertThat(reservedStock()).isEqualTo(1);
    }

    @Test
    void conditionalDatabaseUpdateRollsBackOrderWhenStockIsGone() {
        assertThat(service.createOrGet(message("req-1", "SK-1", 1L, 1)).existing()).isFalse();
        assertThat(service.createOrGet(message("req-2", "SK-2", 2L, 1)).existing()).isFalse();

        assertThatThrownBy(() -> service.createOrGet(message("req-3", "SK-3", 3L, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("数据库库存不足");

        assertThat(count("t_seckill_order")).isEqualTo(2);
        assertThat(count("t_stock_ledger")).isEqualTo(2);
        assertThat(availableStock()).isZero();
        assertThat(reservedStock()).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM t_seckill_order WHERE request_id = 'req-3'",
                Integer.class
        )).isZero();
    }

    @Test
    void databasePerUserLimitIsDefenseInDepth() {
        assertThat(service.createOrGet(message("req-1", "SK-1", 7L, 1)).existing()).isFalse();

        assertThatThrownBy(() -> service.createOrGet(message("req-2", "SK-2", 7L, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("限购");

        assertThat(count("t_seckill_order")).isEqualTo(1);
        assertThat(availableStock()).isEqualTo(1);
    }

    private SeckillOrderMessage message(String requestId, String orderNo, long userId, int quantity) {
        return new SeckillOrderMessage(requestId, orderNo, userId, 1001L, quantity);
    }

    private int count(String table) {
        Integer value = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return value == null ? 0 : value;
    }

    private int availableStock() {
        Integer value = jdbc.queryForObject(
                "SELECT available_stock FROM t_seckill_sku WHERE sku_id = 1001",
                Integer.class
        );
        return value == null ? -1 : value;
    }

    private int reservedStock() {
        Integer value = jdbc.queryForObject(
                "SELECT reserved_stock FROM t_seckill_sku WHERE sku_id = 1001",
                Integer.class
        );
        return value == null ? -1 : value;
    }
}
