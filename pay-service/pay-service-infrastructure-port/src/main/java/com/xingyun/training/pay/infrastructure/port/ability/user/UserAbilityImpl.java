package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseReader;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 将用户域查买家的结果转换为支付域买家信息。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Component
@RequiredArgsConstructor
public class UserAbilityImpl implements UserAbility {

    /** 用户域 Feign 客户端。 */
    private final UserProxy users;

    /** 上游响应读取器。 */
    private final UpstreamResponseReader responses;

    /** 用户域买家不存在。 */
    private static final int BUYER_NOT_FOUND = 2001;

    /** 用户域买家已禁用。 */
    private static final int BUYER_DISABLED = 2002;

    /** 用户域账号已禁用。 */
    private static final int ACCOUNT_DISABLED = 1003;

    /**
     * {@inheritDoc}
     * <p>重点方法：按买家档案 ID 查用户域，再把外部响应转换为支付域的 {@code BuyerInfo}。
     * 例如传入 {@code buyerId=41} 就请求 {@code /api/buyers/41}，响应里的
     * {@code accountId=900} 作为关联账号单独保留。账号和买家的映射由调用方确认。
     *
     * <p>先处理上游失败业务码，查无买家映射为 404，明确禁用映射为 403。
     * 业务成功后，再检查响应中的买家 ID 是否和入参一致，状态是否为 0 或 1。
     * 成功响应里状态为 0 时照常保留这个值，由下单编排据此拒绝禁用买家。
     */
    @Override
    public BuyerInfo getBuyer(Long buyerId) {
        if (buyerId == null || buyerId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        var reply = responses.read(() -> users.getBuyer(buyerId));
        if (!reply.isSuccess()) {
            throw new BizException(switch (reply.code()) {
                case BUYER_NOT_FOUND -> ErrorCode.NOT_FOUND;
                case BUYER_DISABLED, ACCOUNT_DISABLED -> ErrorCode.FORBIDDEN;
                default -> reply.standardError();
            });
        }
        BuyerData data = responses.requireObject(reply, BuyerData.class);
        if (!Objects.equals(buyerId, data.buyerId())
                || (!Objects.equals(data.status(), BuyerInfo.ENABLED)
                && !Objects.equals(data.status(), BuyerInfo.DISABLED))) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(data.buyerId());
        buyer.setAccountId(data.accountId());
        buyer.setName(data.name());
        buyer.setStatus(data.status());
        return buyer;
    }

    /**
     * 用户域响应中支付服务需要的买家字段。
     *
     * @param buyerId 买家档案 ID
     * @param accountId 关联账号 ID
     * @param name 买家姓名
     * @param status 买家启用状态
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BuyerData(Long buyerId, Long accountId, String name, Integer status) {
    }
}
