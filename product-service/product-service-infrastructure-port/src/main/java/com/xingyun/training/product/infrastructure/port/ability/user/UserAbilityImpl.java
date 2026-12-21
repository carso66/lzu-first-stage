package com.xingyun.training.product.infrastructure.port.ability.user;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxyConstants;
import feign.FeignException;
import feign.Response;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

/**
 * 用户域防腐适配：严格验证上游协议并映射本域语义，不依赖上游 DTO 或猜测编号。
 * 401/403 保留认证/权限语义，其余失败或不可信响应统一 503，不把远程异常或响应体暴露给调用方。
 */
@Service
public class UserAbilityImpl implements UserAbility {

    /** 严格协议解析专用 mapper，不修改商品 HTTP 的全局 Jackson 配置。 */
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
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

    /** 每次查询真实用户服务；不缓存身份、不修改商品数据，确保关闭成功及失败响应。 */
    @Override
    public SellerIdentity currentSeller(Long accountId) {
        if (accountId == null || accountId <= 0) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        try (Response response = userProxy.currentSeller()) {
            if (response == null) {
                throw unavailable();
            }
            if (response.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            if (response.status() == 403) {
                throw new BizException(ErrorCode.FORBIDDEN);
            }
            if (response.status() != 200 || response.body() == null) {
                throw unavailable();
            }
            try (InputStream input = response.body().asInputStream()) {
                byte[] bytes = input.readNBytes(UserProxyConstants.MAX_RESPONSE_BYTES + 1);
                if (bytes.length > UserProxyConstants.MAX_RESPONSE_BYTES) {
                    throw unavailable();
                }
                return parseIdentity(bytes, accountId);
            }
        } catch (FeignException | IOException exception) {
            // 网络、读取或 JSON 故障都拒绝；不透传可能包含 Token/地址/响应体的底层异常。
            throw unavailable();
        }
    }

    /** 严格检查 code 与正整数编号，避免缺失值、字符串、小数或溢出被宽松反序列化接受。 */
    private SellerIdentity parseIdentity(byte[] bytes, Long expectedAccountId) throws IOException {
        JsonNode root = mapper.readTree(bytes);
        if (root == null || !root.isObject()) {
            throw unavailable();
        }
        JsonNode code = root.path("code");
        JsonNode data = root.path("data");
        if (!code.isIntegralNumber() || !code.canConvertToInt() || code.intValue() != 0 || !data.isObject()) {
            throw unavailable();
        }
        JsonNode account = data.path("accountId");
        JsonNode seller = data.path("sellerId");
        if (!isPositiveLong(account) || !isPositiveLong(seller)
                || account.longValue() != expectedAccountId.longValue()) {
            throw unavailable();
        }
        return SellerIdentity.of(account.longValue(), seller.longValue());
    }

    /** 只接受可精确表达的正 Long，不允许使用 asLong 的默认 0 或字符串转换。 */
    private boolean isPositiveLong(JsonNode node) {
        return node.isIntegralNumber() && node.canConvertToLong() && node.longValue() > 0;
    }

    /** 固定的本域失败语义，不夹带上游错误消息或响应体。 */
    private BizException unavailable() {
        return new BizException(ErrorCode.USER_SERVICE_UNAVAILABLE);
    }
}
