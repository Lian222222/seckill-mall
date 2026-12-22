package com.example.seckill.order.mq;

import com.example.seckill.common.mq.SeckillMq;
import com.example.seckill.common.mq.SeckillOrderMessage;
import com.example.seckill.order.service.DeadLetterRecoveryService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterListener {
    private final DeadLetterRecoveryService recovery;

    public DeadLetterListener(DeadLetterRecoveryService recovery) {
        this.recovery = recovery;
    }

    @RabbitListener(
            queues = SeckillMq.DEAD_LETTER_QUEUE,
            containerFactory = "dlqListenerContainerFactory"
    )
    public void onDeadLetter(SeckillOrderMessage message) {
        recovery.recover(message);
    }
}

