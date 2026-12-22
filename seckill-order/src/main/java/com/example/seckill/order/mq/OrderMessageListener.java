package com.example.seckill.order.mq;

import com.example.seckill.common.mq.SeckillMq;
import com.example.seckill.common.mq.SeckillOrderMessage;
import com.example.seckill.order.service.OrderMessageWorker;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderMessageListener {
    private final OrderMessageWorker worker;

    public OrderMessageListener(OrderMessageWorker worker) {
        this.worker = worker;
    }

    @RabbitListener(
            queues = SeckillMq.ORDER_CREATE_QUEUE,
            containerFactory = "orderListenerContainerFactory"
    )
    public void onMessage(SeckillOrderMessage message) {
        worker.handle(message);
    }
}

