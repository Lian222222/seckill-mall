package com.example.seckill.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.common.dto.OrderView;
import com.example.seckill.order.entity.SeckillOrderEntity;
import com.example.seckill.order.repository.StoredOrder;
import com.example.seckill.order.repository.UserOrderTotal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SeckillOrderMapper extends BaseMapper<SeckillOrderEntity> {

    @Select("""
            SELECT order_no, request_id, user_id, sku_id, quantity, amount, status
            FROM t_seckill_order
            WHERE request_id = #{requestId}
            FOR UPDATE
            """)
    StoredOrder selectStoredForUpdate(@Param("requestId") String requestId);

    @Select("""
            SELECT order_no, request_id, user_id, sku_id, quantity, amount, status, created_at
            FROM t_seckill_order
            WHERE request_id = #{requestId}
            """)
    OrderView selectOrderViewById(@Param("requestId") String requestId);

    @Select("""
            SELECT order_no, request_id, user_id, sku_id, quantity, amount, status, created_at
            FROM t_seckill_order
            WHERE user_id = #{userId}
            ORDER BY created_at DESC
            LIMIT #{limit}
            """)
    List<OrderView> selectOrderViewsByUserId(@Param("userId") long userId, @Param("limit") int limit);

    @Select("""
            SELECT quantity
            FROM t_seckill_order
            WHERE sku_id = #{skuId} AND user_id = #{userId} AND status = 'CREATED'
            FOR UPDATE
            """)
    List<Integer> selectCreatedQuantitiesForUpdate(
            @Param("skuId") long skuId,
            @Param("userId") long userId
    );

    @Select("""
            SELECT request_id
            FROM t_seckill_order
            WHERE status = 'CREATED' AND created_at < #{cutoff}
            ORDER BY created_at
            LIMIT #{limit}
            """)
    List<String> selectExpiredCreatedRequestIds(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("limit") int limit
    );

    @Select("""
            SELECT sku_id, user_id, SUM(quantity) AS bought_quantity
            FROM t_seckill_order
            WHERE status = 'CREATED'
            GROUP BY sku_id, user_id
            """)
    List<UserOrderTotal> selectUserOrderTotals();

    @Update("""
            UPDATE t_seckill_order
            SET status = 'CANCELLED'
            WHERE request_id = #{requestId} AND user_id = #{userId} AND status = 'CREATED'
            """)
    int cancelOrder(@Param("requestId") String requestId, @Param("userId") long userId);

    @Update("""
            UPDATE t_seckill_order
            SET status = 'PAID'
            WHERE request_id = #{requestId} AND status = 'CREATED'
            """)
    int payOrder(@Param("requestId") String requestId);
}

