package com.xingyun.training.pay.infrastructure.port.rpc.product;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** 仅注册需要的 ProductProxy，不扫描本地支付 Facade。 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = ProductProxy.class)
public class ProductClientConfiguration {
}
