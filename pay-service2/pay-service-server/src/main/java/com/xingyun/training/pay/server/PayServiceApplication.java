package com.xingyun.training.pay.server;

import com.xingyun.training.pay.infrastructure.port.config.UpstreamFeignConfiguration;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.user.client.facade.AccountFacade;
import com.xingyun.training.user.client.facade.BuyerFacade;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * <p> @description 支付服务启动类。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@SpringBootApplication(scanBasePackages = "com.xingyun.training.pay")
@EnableDiscoveryClient
@EnableFeignClients(clients = {BuyerFacade.class, AccountFacade.class, ProductFacade.class},
        defaultConfiguration = UpstreamFeignConfiguration.class)
@MapperScan("com.xingyun.training.pay.infrastructure.db.mapper")
public class PayServiceApplication {
    /** 启动支付服务。 */
    public static void main(String[] args) {
        SpringApplication.run(PayServiceApplication.class, args);
    }
}
