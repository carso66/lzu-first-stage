package com.xingyun.training.user.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * <p> @description 用户服务启动类。
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.user")
@EnableDiscoveryClient
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
