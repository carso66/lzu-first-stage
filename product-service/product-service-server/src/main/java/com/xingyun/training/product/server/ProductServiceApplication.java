package com.xingyun.training.product.server;

import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * <p> @description 商品服务启动类。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.product")
@EnableDiscoveryClient
@EnableFeignClients(clients = UserProxy.class)
public class ProductServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
