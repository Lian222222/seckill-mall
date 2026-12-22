package com.example.seckill.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

@SpringBootConfiguration
@EnableAutoConfiguration
@MapperScan("com.example.seckill.order.mapper")
public class TestMybatisApplication {
}
