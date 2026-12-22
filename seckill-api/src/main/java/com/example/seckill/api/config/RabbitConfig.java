package com.example.seckill.api.config;

import com.example.seckill.common.mq.SeckillMq;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    DirectExchange orderExchange() {
        return new DirectExchange(SeckillMq.EXCHANGE, true, false);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(SeckillMq.DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    Queue orderCreateQueue() {
        return QueueBuilder.durable(SeckillMq.ORDER_CREATE_QUEUE)
                .deadLetterExchange(SeckillMq.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(SeckillMq.DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(SeckillMq.DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Binding orderBinding(Queue orderCreateQueue, DirectExchange orderExchange) {
        return BindingBuilder.bind(orderCreateQueue)
                .to(orderExchange)
                .with(SeckillMq.ORDER_CREATE_ROUTING_KEY);
    }

    @Bean
    Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(SeckillMq.DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}

