package com.xingyun.training.pay.server.config;

import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * 装配支付服务调用的用户域和商品域 Feign 客户端。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = {UserProxy.class, ProductProxy.class})
public class PayFeignConfig {
}
