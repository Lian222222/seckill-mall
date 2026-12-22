package com.example.seckill.api.service;

import com.example.seckill.api.config.SeckillProperties;
import com.example.seckill.common.mq.SeckillMq;
import com.example.seckill.common.mq.SeckillOrderMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class MessagePublisher {
    private static final Logger log = LoggerFactory.getLogger(MessagePublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final SeckillProperties properties;

    public MessagePublisher(RabbitTemplate rabbitTemplate, SeckillProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public PublishOutcome publish(SeckillOrderMessage message) {
        CorrelationData correlation = new CorrelationData(message.requestId());
        try {
            rabbitTemplate.convertAndSend(
                    SeckillMq.EXCHANGE,
                    SeckillMq.ORDER_CREATE_ROUTING_KEY,
                    message,
                    correlation
            );
            CorrelationData.Confirm confirm = correlation.getFuture().get(
                    properties.getConfirmTimeoutMs(),
                    TimeUnit.MILLISECONDS
            );
            if (confirm == null || !confirm.isAck() || correlation.getReturned() != null) {
                log.warn("RabbitMQ rejected requestId={}, confirm={}, returned={}",
                        message.requestId(), confirm, correlation.getReturned());
                return PublishOutcome.REJECTED;
            }
            return PublishOutcome.CONFIRMED;
        } catch (TimeoutException ex) {
            log.warn("RabbitMQ confirm timed out for requestId={}", message.requestId());
            return PublishOutcome.UNKNOWN;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return PublishOutcome.UNKNOWN;
        } catch (Exception ex) {
            // 连接可能是在 Broker 收到消息之后断开的，结果不确定。
            log.warn("RabbitMQ publish outcome is unknown for requestId={}: {}",
                    message.requestId(), ex.getMessage());
            return PublishOutcome.UNKNOWN;
        }
    }
}

