package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.product.StockDeductionUnknownException;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseReader;
import com.xingyun.training.pay.infrastructure.port.rpc.UpstreamResponseReader.Reply;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy.DeductRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

/**
 * 将商品域的查询和扣减结果转换为支付域的商品能力。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Component
@RequiredArgsConstructor
public class ProductAbilityImpl implements ProductAbility {

    /** W2 商品不存在。 */
    private static final int PRODUCT_NOT_FOUND = 4101;

    /** W2 SKU 不存在。 */
    private static final int SKU_NOT_FOUND = 4201;

    /** W2 扣减被拒绝，可能为库存不足或商品、SKU 不可售。 */
    private static final int STOCK_CONFLICT = 4202;

    /** 商品域的上架状态。 */
    private static final String PRODUCT_ON = "ON";

    /** 商品域详情返回的合法商品状态。 */
    private static final Set<String> PRODUCT_STATUSES = Set.of(PRODUCT_ON, "OFF", "DRAFT");

    /** 商品域 Feign 客户端。 */
    private final ProductProxy products;

    /** 上游响应读取器。 */
    private final UpstreamResponseReader responses;

    /**
     * {@inheritDoc}
     * <p>重点方法：两次查询拼出一份供订单计价使用的 {@code SkuInfo}。
     *
     * <ol>
     *   <li>按 SKU ID 调内部规格接口。以 SKU 101 为例，得到所属商品 201、单价 1000 分、
     *       查询时库存和规格可售状态。</li>
     *   <li>按商品 ID 201 调商品详情。详情补齐商品名称，同时核对返回的是同一件商品。</li>
     *   <li>商品详情也显示已上架时，沿用 SKU 查询的可售状态。商品若已下架或处于草稿，
     *       结果统一标为不可售。这能覆盖两次查询之间商品下架的情况。</li>
     * </ol>
     *
     * <p>库存字段反映查询当时的数量。并发购买是否扣得到，要看商品域随后返回的扣减结果。
     */
    @Override
    public SkuInfo getSku(Long skuId) {
        if (skuId == null || skuId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        SkuData sku = loadSku(skuId);
        Reply reply = responses.read(() -> products.getProduct(sku.productId()));
        if (!reply.isSuccess()) {
            throw new BizException(productError(reply));
        }

        ProductData product = responses.requireObject(reply, ProductData.class);
        if (!Objects.equals(sku.productId(), product.id()) || product.name() == null || product.name().isBlank()
                || product.status() == null || !PRODUCT_STATUSES.contains(product.status())) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        SkuInfo result = new SkuInfo();
        result.setSkuId(sku.id());
        result.setProductId(sku.productId());
        result.setProductName(product.name());
        result.setPrice(sku.price());
        result.setStock(sku.stock());
        result.setStatus(PRODUCT_ON.equals(product.status()) ? sku.status() : SkuInfo.NOT_SALEABLE);
        return result;
    }

    /**
     * {@inheritDoc}
     * <p>重点方法：只发送一次扣减请求，并区分「已扣」「明确拒绝」和「结果未知」。
     *
     * <ol>
     *   <li>{@code code=0} 且 {@code data} 是布尔值 {@code true}，才返回 {@code true}。
     *       这时调用方才能把本次 SKU 和数量记入已确认扣减的清单。</li>
     *   <li>商品域返回 4202 表示本次已被拒绝。由于同一个码也用于商品或规格不可售，
     *       只进行一次 SKU 查询辅助分类。SKU 明确不存在等其他已知拒绝则直接转换业务码。</li>
     *   <li>连接断开、上游 5xx、响应无法解码，或成功包装没有明确给出布尔值 {@code true}，
     *       都按结果未知处理。比如商品域可能先扣了 2 件，随后网络断开，
     *       因此不能把这一次当成缺货，也不能直接重发。</li>
     * </ol>
     */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        if (skuId == null || skuId <= 0 || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Reply reply;
        try {
            reply = responses.read(() -> products.deductStock(skuId, new DeductRequest(quantity)));
        } catch (BizException exception) {
            throw new StockDeductionUnknownException();
        }
        if (reply.isSuccess()) {
            if (reply.data().isBoolean() && reply.data().booleanValue()) {
                return true;
            }
            throw new StockDeductionUnknownException();
        }
        if (reply.code() == STOCK_CONFLICT) {
            throw new BizException(recheckStockConflict(skuId, quantity));
        }

        ErrorCode error = productError(reply);
        if (error == ErrorCode.INTERNAL_ERROR) {
            throw new StockDeductionUnknownException();
        }
        throw new BizException(error);
    }

    /**
     * 重点方法：收到 4202 后只读复查，给已确认的拒绝选择更准确的错误码。
     * <p>先看可售状态。当前不可售时返回 {@code PARAM_ERROR}；当前可售且库存比购买量少时，
     * 例如想买 2 件、查到只剩 1 件，返回 {@code STOCK_NOT_ENOUGH}。其他情况保留系统错误。
     * <p>这里看到的是拒绝后的 SKU 状态，不能还原扣减当时的情况，也不会再发一次扣减请求。
     * 复查失败和扣减结果未知是两件事，因为这条路径已经收到明确拒绝。
     *
     * @param skuId 被拒绝的 SKU ID
     * @param quantity 原请求购买数量
     * @return 能够根据复查结果得到的支付域错误码
     */
    private ErrorCode recheckStockConflict(Long skuId, int quantity) {
        SkuData sku = loadSku(skuId);
        if (sku.status() == SkuInfo.NOT_SALEABLE) {
            return ErrorCode.PARAM_ERROR;
        }
        if (sku.stock() < quantity) {
            return ErrorCode.STOCK_NOT_ENOUGH;
        }
        return ErrorCode.INTERNAL_ERROR;
    }

    /**
     * 读取并校验商品域返回的 SKU 数据，供计价查询和 4202 复查共用。
     *
     * @param skuId 待查询的 SKU ID
     * @return ID 匹配，且具备商品 ID、单价、库存和可售状态的 SKU 数据
     * @throws BizException 上游明确拒绝请求或返回的数据不满足上述条件时
     */
    private SkuData loadSku(Long skuId) {
        Reply reply = responses.read(() -> products.getSku(skuId));
        if (!reply.isSuccess()) {
            throw new BizException(productError(reply));
        }
        SkuData data = responses.requireObject(reply, SkuData.class);
        if (!Objects.equals(skuId, data.id()) || data.productId() == null || data.productId() <= 0
                || data.price() == null || data.stock() == null || data.stock() < 0
                || (!Objects.equals(data.status(), SkuInfo.SALEABLE)
                && !Objects.equals(data.status(), SkuInfo.NOT_SALEABLE))) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return data;
    }

    /** 将商品域已知的参数和资源错误转换为支付域错误。 */
    private ErrorCode productError(Reply reply) {
        return switch (reply.code()) {
            case SKU_NOT_FOUND, PRODUCT_NOT_FOUND -> ErrorCode.PARAM_ERROR;
            default -> reply.standardError();
        };
    }

    /**
     * 商品域内部 SKU 查询中支付服务需要的字段。
     *
     * @param id SKU ID
     * @param productId 所属商品 ID
     * @param price 当前价格，单位为分
     * @param stock 当前库存数量
     * @param status 综合商品与 SKU 的可售状态
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SkuData(Long id, Long productId, Long price, Integer stock, Integer status) {
    }

    /**
     * 商品域详情中支付服务需要的字段。
     *
     * @param id 商品 ID
     * @param name 商品名称
     * @param status 商品上架状态
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProductData(Long id, String name, String status) {
    }
}
