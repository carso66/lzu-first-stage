package com.xingyun.training.pay.server;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * <p> @description 支付服务启动类。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.pay")
@EnableDiscoveryClient
@MapperScan("com.xingyun.training.pay.infrastructure.db.mapper")
public class PayServiceApplication {
    /** 启动支付服务。 */
    public static void main(String[] args) {
        SpringApplication.run(PayServiceApplication.class, args);
    }
}
