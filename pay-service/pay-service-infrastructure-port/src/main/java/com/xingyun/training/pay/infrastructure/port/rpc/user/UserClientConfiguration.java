package com.xingyun.training.pay.infrastructure.port.rpc.user;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** 仅注册需要的 UserProxy，不扫描本地支付 Facade。 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = UserProxy.class)
public class UserClientConfiguration {
}
