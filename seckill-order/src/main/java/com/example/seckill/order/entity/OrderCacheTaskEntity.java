package com.example.seckill.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_order_cache_task")
public class OrderCacheTaskEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskType;
    private String requestId;
    private String orderNo;
    private Long skuId;
    private Long userId;
    private Integer quantity;
    private String status;
    private Integer retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

