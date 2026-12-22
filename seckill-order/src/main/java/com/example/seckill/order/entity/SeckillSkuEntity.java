package com.example.seckill.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_seckill_sku")
public class SeckillSkuEntity {
    @TableId(value = "sku_id", type = IdType.INPUT)
    private Long skuId;
    private String productName;
    private BigDecimal price;
    private Integer totalStock;
    private Integer availableStock;
    private Integer reservedStock;
    private Integer perUserLimit;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

