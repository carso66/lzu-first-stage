package com.xingyun.training.product.infrastructure.port.rpc.user;

import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 只声明当前卖家窄契约，不引入 user-service-client 或扫描全部客户端。
 * 使用原始响应供适配层严格检查 HTTP、JSON 与编号，避免缺失 code 被 int 默认值误判为成功。
 */
@FeignClient(name = UserProxyConstants.SERVICE_NAME, contextId = UserProxyConstants.CONTEXT_ID,
        url = "${app.user-service.url:}", configuration = UserFeignConfiguration.class)
public interface UserProxy {

    /** 不向上游传入账号/卖家参数，身份由透传 Token 决定；响应由调用方负责关闭。 */
    @GetMapping(UserProxyConstants.CURRENT_SELLER_PATH)
    Response currentSeller();
}
