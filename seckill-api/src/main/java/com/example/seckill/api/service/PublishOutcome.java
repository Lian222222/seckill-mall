package com.example.seckill.api.service;

enum PublishOutcome {
    /** Broker 已确认接收。 */
    CONFIRMED,
    /** Broker 明确 nack，或消息不可路由。此时可以安全补偿。 */
    REJECTED,
    /** 超时/连接中断，状态未知。不能贸然补库存，留给定时任务重投。 */
    UNKNOWN
}

