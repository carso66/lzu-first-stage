package com.xingyun.training.pay.infrastructure.port.rpc.user;

import com.xingyun.training.pay.infrastructure.port.rpc.PayUpstreamFeignConfig;
import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * W3 所需的用户域查买家接口。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@FeignClient(name = "user-service", contextId = "payUserProxy", configuration = PayUpstreamFeignConfig.class)
public interface UserProxy {

    /**
     * 按买家档案 ID 查询用户域。
     *
     * @param buyerId 真实买家 ID
     * @return 待适配器解码和关闭的上游响应
     */
    @GetMapping("/api/buyers/{buyerId}")
    Response getBuyer(@PathVariable("buyerId") Long buyerId);
}
