package com.example.seckill.common.mq;

public final class SeckillMq {
    public static final String EXCHANGE = "seckill.order.exchange";
    public static final String ORDER_CREATE_QUEUE = "seckill.order.create.queue";
    public static final String ORDER_CREATE_ROUTING_KEY = "seckill.order.create";

    public static final String DEAD_LETTER_EXCHANGE = "seckill.order.dlx";
    public static final String DEAD_LETTER_QUEUE = "seckill.order.create.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "seckill.order.dead";

    private SeckillMq() {
    }
}

