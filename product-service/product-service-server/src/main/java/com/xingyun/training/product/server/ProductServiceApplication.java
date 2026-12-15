package com.xingyun.training.product.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * <p> @description 商品服务启动类；Feign 客户端来自 user-service-client 包，需显式指定扫描包。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.product")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.xingyun.training.user.client.facade")
public class ProductServiceApplication {

    /**
     * 启动入口。
     */
    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
