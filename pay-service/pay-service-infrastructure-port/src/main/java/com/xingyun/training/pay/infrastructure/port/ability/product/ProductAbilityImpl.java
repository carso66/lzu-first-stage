package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseSupport;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseSupport.Failure;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxyConstants;
import com.xingyun.training.pay.infrastructure.port.rpc.product.StockDeductPayload;
import feign.FeignException;
import feign.Response;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Set;

/**
 * 商品域防腐适配：严格验证 SKU、商品名称与扣库存响应，不依赖上游 DTO。
 * 只负责取数和失败映射，不判断可售资格；任何网络/协议失败都不继续业务流程。
 */
@Service
public class ProductAbilityImpl implements ProductAbility {

    /** 与商品域当前枚举保持一致的合法商品状态。 */
    private static final Set<String> PRODUCT_STATUSES = Set.of("DRAFT", "ON", "OFF");
    /** 仅通过窄代理访问商品服务，业务层不直接依赖 Feign。 */
    private final ProductProxy productProxy;

    /** 注入唯一窄代理，便于独立测试协议适配而不启动远程服务。 */
    public ProductAbilityImpl(ProductProxy productProxy) {
        this.productProxy = productProxy;
    }

    /** 供应用层 Provider 明确选择真实实现。 */
    @Override
    public String provider() {
        return AbilityConstants.FEIGN;
    }

    /** 实时查询 SKU，非法入参在本地以参数错误拒绝，不发往上游。 */
    @Override
    public SkuInfo getSku(Long skuId) {
        requirePositiveSku(skuId);
        try (Response response = productProxy.getSku(skuId)) {
            if (response == null) {
                throw unavailable();
            }
            if (response.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            JsonNode root = readObject(response, ProductProxyConstants.MAX_RESPONSE_BYTES);
            int code = UpstreamResponseSupport.requireIntCode(root);
            if (response.status() == 200 && code == 0) {
                return parseSku(root.path("data"));
            }
            throw UpstreamResponseSupport.toException(UpstreamResponseSupport.classify(
                    response.status(), code, this::skuStatusFailure, this::skuCodeFailure));
        } catch (FeignException | IOException exception) {
            throw unavailable();
        }
    }

    /** 实时查询商品名称快照，只读取 id 与 name，不把完整商品对象带入支付领域。 */
    @Override
    public ProductInfo getProduct(Long productId) {
        if (productId == null || productId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        try (Response response = productProxy.getProduct(productId)) {
            if (response == null) {
                throw unavailable();
            }
            if (response.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            JsonNode root = readObject(response, ProductProxyConstants.MAX_PRODUCT_RESPONSE_BYTES);
            int code = UpstreamResponseSupport.requireIntCode(root);
            if (response.status() == 200 && code == 0) {
                return parseProduct(root.path("data"));
            }
            throw UpstreamResponseSupport.toException(UpstreamResponseSupport.classify(
                    response.status(), code, this::productStatusFailure, this::productCodeFailure));
        } catch (FeignException | IOException exception) {
            throw unavailable();
        }
    }

    /** 扣减库存有副作用，只调用一次；仅 HTTP 200、code=0、data=true 算成功。 */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        requirePositiveSku(skuId);
        if (quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        try (Response response = productProxy.deductStock(skuId, new StockDeductPayload(quantity))) {
            if (response == null) {
                throw unavailable();
            }
            if (response.status() == 401) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            JsonNode root = readObject(response, ProductProxyConstants.MAX_RESPONSE_BYTES);
            int code = UpstreamResponseSupport.requireIntCode(root);
            if (response.status() == 200 && code == 0) {
                // data=false 不是“库存不足”的稳定信号，按协议异常拒绝且绝不返回 false。
                if (!root.path("data").isBoolean() || !root.path("data").booleanValue()) {
                    throw unavailable();
                }
                return true;
            }
            throw UpstreamResponseSupport.toException(UpstreamResponseSupport.classify(
                    response.status(), code, this::deductStatusFailure, this::deductCodeFailure));
        } catch (FeignException | IOException exception) {
            throw unavailable();
        }
    }

    /** 统一读取有界 JSON 对象，读取/解析异常由调用处转换为依赖故障。 */
    private JsonNode readObject(Response response, int maxBytes) throws IOException {
        return UpstreamResponseSupport.parseObject(UpstreamResponseSupport.readBody(response, maxBytes));
    }

    /** 校验并映射真实 SkuResponse 的七个必填字段，sellable 允许 true/false 但不可缺。 */
    private SkuInfo parseSku(JsonNode data) {
        String productStatus = data.path("productStatus").textValue();
        if (!data.isObject()
                || !UpstreamResponseSupport.isPositiveLong(data.path("id"))
                || !UpstreamResponseSupport.isPositiveLong(data.path("productId"))
                || !data.path("spec").isTextual()
                || !UpstreamResponseSupport.isNonNegativeLong(data.path("price"))
                || !UpstreamResponseSupport.isNonNegativeInt(data.path("stock"))
                || !UpstreamResponseSupport.isIntInRange(data.path("status"), 0, 1)
                || !data.path("productStatus").isTextual()
                || productStatus == null || !PRODUCT_STATUSES.contains(productStatus)
                || !data.path("sellable").isBoolean()) {
            throw unavailable();
        }
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(data.path("id").longValue());
        sku.setProductId(data.path("productId").longValue());
        sku.setSpec(data.path("spec").textValue());
        sku.setPrice(data.path("price").longValue());
        sku.setStock(data.path("stock").intValue());
        sku.setStatus(data.path("status").intValue());
        sku.setProductStatus(productStatus);
        sku.setSellable(data.path("sellable").booleanValue());
        return sku;
    }

    /** 校验并映射支付域需要的商品编号与名称。 */
    private ProductInfo parseProduct(JsonNode data) {
        if (!data.isObject()
                || !UpstreamResponseSupport.isPositiveLong(data.path("id"))
                || !data.path("name").isTextual()) {
            throw unavailable();
        }
        ProductInfo product = new ProductInfo();
        product.setProductId(data.path("id").longValue());
        product.setName(data.path("name").textValue());
        return product;
    }

    /** 上游约定这两类 HTTP 失败都表示入参对应的 SKU 不可用。 */
    private Failure skuStatusFailure(int status) {
        return switch (status) {
            case 403, 404 -> Failure.PARAM_ERROR;
            default -> null;
        };
    }

    /** 4201 表示 SKU 不存在，统一映射为支付域参数错误。 */
    private Failure skuCodeFailure(int code) {
        return switch (code) {
            case 403, 404, 4201 -> Failure.PARAM_ERROR;
            default -> null;
        };
    }

    /** 商品不存在只认 404，403 等其他失败不能伪装成参数错误。 */
    private Failure productStatusFailure(int status) {
        return status == 404 ? Failure.PARAM_ERROR : null;
    }

    /** 4101 表示商品不存在，统一映射为支付域参数错误。 */
    private Failure productCodeFailure(int code) {
        return switch (code) {
            case 404, 4101 -> Failure.PARAM_ERROR;
            default -> null;
        };
    }

    /** 扣库存约定：未上架/禁用/SKU不存在属于参数错误，竞争失败映射库存不足。 */
    private Failure deductStatusFailure(int status) {
        return switch (status) {
            case 403, 404 -> Failure.PARAM_ERROR;
            case 409 -> Failure.STOCK_NOT_ENOUGH;
            default -> null;
        };
    }

    /** 业务码与 HTTP 状态同时出现时按已认可信号检查冲突，见 UpstreamResponseSupport.classify。 */
    private Failure deductCodeFailure(int code) {
        return switch (code) {
            case 403, 404, 4201 -> Failure.PARAM_ERROR;
            case 409, 4202 -> Failure.STOCK_NOT_ENOUGH;
            default -> null;
        };
    }

    /** 调用方应先校验；实现再做一次防御，保证非法编号不会被发往商品域。 */
    private void requirePositiveSku(Long skuId) {
        if (skuId == null || skuId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    /** 固定的本域依赖故障语义，不夹带上游错误消息或响应体。 */
    private BizException unavailable() {
        return new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE);
    }
}
