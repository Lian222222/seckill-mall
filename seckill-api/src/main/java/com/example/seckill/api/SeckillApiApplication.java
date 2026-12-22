package com.example.seckill.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@EnableFeignClients
@EnableDiscoveryClient
@MapperScan("com.example.seckill.api.mapper")
@SpringBootApplication
public class SeckillApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(SeckillApiApplication.class, args);
    }
}

