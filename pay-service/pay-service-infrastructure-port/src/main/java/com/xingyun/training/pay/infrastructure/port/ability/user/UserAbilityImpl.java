package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseSupport;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseSupport.Failure;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxyConstants;
import feign.FeignException;
import feign.Response;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * 用户域防腐适配：严格验证当前买家响应并映射支付域语义，不依赖上游 DTO。
 * 401 保留未登录语义；403/404 或买家不存在/禁用业务码映射为无权限；其余失败统一依赖故障。
 */
@Service
public class UserAbilityImpl implements UserAbility {

    /** 仅通过窄代理访问用户服务，业务层不直接依赖 Feign。 */
    private final UserProxy userProxy;

    /** 注入唯一窄代理，便于独立测试协议适配而不启动远程服务。 */
    public UserAbilityImpl(UserProxy userProxy) {
        this.userProxy = userProxy;
    }

    /** 供应用层 Provider 明确选择真实实现。 */
    @Override
    public String provider() {
        return AbilityConstants.FEIGN;
    }

    /** 每次实时查询当前买家，不缓存身份；成功与失败都关闭原始响应。 */
    @Override
    public BuyerInfo currentBuyer() {
        try (Response response = userProxy.currentBuyer()) {
            if (response == null) {
                throw unavailable();
            }
            // 401 优先保留认证语义，不依赖错误正文是否可解析。
            if (response.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            JsonNode root = UpstreamResponseSupport.parseObject(
                    UpstreamResponseSupport.readBody(response, UserProxyConstants.MAX_RESPONSE_BYTES));
            int code = UpstreamResponseSupport.requireIntCode(root);
            if (response.status() == 200 && code == 0) {
                return parseBuyer(root.path("data"));
            }
            throw UpstreamResponseSupport.toException(UpstreamResponseSupport.classify(
                    response.status(), code, this::statusFailure, this::codeFailure));
        } catch (FeignException | IOException exception) {
            // 网络、读取或 JSON 故障都拒绝；不透传可能含 Token/地址/响应体的底层异常。
            throw unavailable();
        }
    }

    /** 只消费约定的买家字段；status=0 原样返回，由领域服务按业务规则拒绝下单。 */
    private BuyerInfo parseBuyer(JsonNode data) {
        if (!data.isObject()
                || !UpstreamResponseSupport.isPositiveLong(data.path("buyerId"))
                || !UpstreamResponseSupport.isPositiveLong(data.path("accountId"))
                || !data.path("name").isTextual()
                || !UpstreamResponseSupport.isIntInRange(data.path("status"), 0, 1)) {
            throw unavailable();
        }
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(data.path("buyerId").longValue());
        buyer.setAccountId(data.path("accountId").longValue());
        buyer.setName(data.path("name").textValue());
        buyer.setStatus(data.path("status").intValue());
        return buyer;
    }

    /** 仅识别契约约定的用户域失败状态。 */
    private Failure statusFailure(int status) {
        return switch (status) {
            case 403, 404 -> Failure.FORBIDDEN;
            default -> null;
        };
    }

    /** 仅识别契约约定的用户域业务码；通用 403/404 也归入无权限。 */
    private Failure codeFailure(int code) {
        return switch (code) {
            case 403, 404, 2001, 2002 -> Failure.FORBIDDEN;
            default -> null;
        };
    }

    /** 固定的本域依赖故障语义，不夹带上游错误消息或响应体。 */
    private BizException unavailable() {
        return new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE);
    }
}
