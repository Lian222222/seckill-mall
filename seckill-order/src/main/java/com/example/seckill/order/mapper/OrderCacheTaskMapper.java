package com.example.seckill.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.order.entity.OrderCacheTaskEntity;
import com.example.seckill.order.repository.CancelCacheTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface OrderCacheTaskMapper extends BaseMapper<OrderCacheTaskEntity> {

    @Select("""
            SELECT id, request_id, order_no, sku_id, user_id, quantity, retry_count
            FROM t_order_cache_task
            WHERE task_type = 'CANCEL_RELEASE' AND status = 'PENDING'
            ORDER BY id
            LIMIT #{limit}
            """)
    List<CancelCacheTask> selectPendingCancelTasks(@Param("limit") int limit);

    @Update("""
            UPDATE t_order_cache_task
            SET status = 'DONE', retry_count = retry_count + 1
            WHERE id = #{taskId}
            """)
    int markDone(@Param("taskId") long taskId);

    @Update("UPDATE t_order_cache_task SET retry_count = retry_count + 1 WHERE id = #{taskId}")
    int incrementRetry(@Param("taskId") long taskId);
}
