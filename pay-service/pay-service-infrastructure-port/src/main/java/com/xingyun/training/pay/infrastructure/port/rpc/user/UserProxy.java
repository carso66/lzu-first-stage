package com.xingyun.training.pay.infrastructure.port.rpc.user;

import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 只声明当前买家的窄契约，不引入 user-service-client 或扫描全部客户端。
 * 返回原始响应，由支付域适配器严格检查 HTTP、JSON、编号与状态，避免缺失字段被宽松反序列化掩盖。
 */
@FeignClient(name = UserProxyConstants.SERVICE_NAME, contextId = UserProxyConstants.CONTEXT_ID,
        url = "${app.user-service.url:}", configuration = UserFeignConfiguration.class)
public interface UserProxy {

    /** 不向上游传账号/买家参数，身份由透传 Token 决定；响应由调用方负责关闭。 */
    @GetMapping(UserProxyConstants.CURRENT_BUYER_PATH)
    Response currentBuyer();
}
