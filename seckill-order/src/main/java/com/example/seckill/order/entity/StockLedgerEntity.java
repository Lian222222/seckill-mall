package com.example.seckill.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_stock_ledger")
public class StockLedgerEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String requestId;
    private String orderNo;
    private Long skuId;
    private Long userId;
    private Integer quantity;
    private Integer stockChange;
    private String bizType;
    private LocalDateTime createdAt;
}

