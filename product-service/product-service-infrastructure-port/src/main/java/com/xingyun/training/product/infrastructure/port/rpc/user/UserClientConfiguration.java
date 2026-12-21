package com.xingyun.training.product.infrastructure.port.rpc.user;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** 仅注册需要的 UserProxy，不把本地 ProductFacade 注册为另一个 Feign 代理。 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = UserProxy.class)
public class UserClientConfiguration {
}
