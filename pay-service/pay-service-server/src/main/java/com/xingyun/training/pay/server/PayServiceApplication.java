package com.xingyun.training.pay.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * <p> @description 支付服务启动类。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.pay")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.xingyun.training.pay.infrastructure.port.rpc")
public class PayServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PayServiceApplication.class, args);
    }
}
