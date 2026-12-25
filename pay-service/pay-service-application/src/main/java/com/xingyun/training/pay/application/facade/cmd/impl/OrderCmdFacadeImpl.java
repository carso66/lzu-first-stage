package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.support.FacadeResponseMapper;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 下单写用例编排实现。
 *
 * <p>D09-A：本地事务标在本方法上，远程库存扣减也处于同一事务内；
 * 商品域没有回补接口，任何已扣库存后失败都只按 D08-B 记录 ERROR 告警、不回补。
 */
@Service
public class OrderCmdFacadeImpl implements OrderCmdFacade {

    private static final Logger log = LoggerFactory.getLogger(OrderCmdFacadeImpl.class);
    /** 订单号业务前缀，后接 32 位无横线 UUID。 */
    private static final String ORDER_NO_PREFIX = "ORD";

    private final UserAbilityProvider userAbilityProvider;
    private final ProductAbilityProvider productAbilityProvider;
    private final OrderDomainFacade orderDomainFacade;

    /** 构造注入跨域能力提供者与订单领域能力门面，业务不直接依赖 Feign 或仓储。 */
    public OrderCmdFacadeImpl(UserAbilityProvider userAbilityProvider,
                              ProductAbilityProvider productAbilityProvider,
                              OrderDomainFacade orderDomainFacade) {
        this.userAbilityProvider = userAbilityProvider;
        this.productAbilityProvider = productAbilityProvider;
        this.orderDomainFacade = orderDomainFacade;
    }

    /**
     * 创建订单：按 §7.1 固定顺序完成买家校验、商品取数校验、计价快照、逐项扣库存和落单。
     * 本地事务由本方法的注解开启，save 抛出的异常必须原样外抛才能触发回滚。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderResponse create(CreateOrderRequest request) {
        // 与 Controller 的 Bean Validation 等价的前置防御：非法请求不得触发任何远程调用。
        validateCreateOrderRequest(request);

        UserAbility userAbility = userAbilityProvider.getDefault();
        BuyerInfo buyer = userAbility.currentBuyer();
        OrderDomainService.assertBuyerEnabled(buyer);
        Long buyerId = buyer.getBuyerId();

        ProductAbility productAbility = productAbilityProvider.getDefault();
        List<OrderItemRequest> itemRequests = request.getItems();
        List<SkuInfo> skus = new ArrayList<>(itemRequests.size());
        // 先校验完全部 SKU，若前置校验失败则不会扣减任何库存。
        for (OrderItemRequest itemRequest : itemRequests) {
            SkuInfo sku = productAbility.getSku(itemRequest.getSkuId());
            OrderDomainService.assertSkuPurchasable(sku);
            skus.add(sku);
        }

        // D02-A：同一商品编号只查询一次名称；商品名/价格只取调用当时服务的实时值。
        Map<Long, String> productNames = new HashMap<>();
        List<OrderItem> items = new ArrayList<>(skus.size());
        for (int i = 0; i < skus.size(); i++) {
            SkuInfo sku = skus.get(i);
            OrderItemRequest itemRequest = itemRequests.get(i);
            Long productId = sku.getProductId();
            if (productId == null || productId <= 0) {
                // ProductAbility.getProduct 只接受正商品编号，调用前先挡住非法数据，避免发往上游。
                throw new BizException(ErrorCode.PARAM_ERROR, "SKU 所属商品编号不合法");
            }
            if (!productNames.containsKey(productId)) {
                ProductInfo product = productAbility.getProduct(productId);
                productNames.put(productId, product == null ? null : product.getName());
            }

            OrderItem item = new OrderItem();
            // 快照与后续扣减都使用本次请求确认过的 SKU 编号，不信任不同的上游回显编号。
            item.setSkuId(itemRequest.getSkuId());
            item.setProductName(productNames.get(productId));
            item.setPrice(sku.getPrice());
            item.setQuantity(itemRequest.getQuantity());
            items.add(item);
        }

        String orderNo = newOrderNo();
        // 计价、重复 SKU、名称长度、金额溢出等规则全部交给领域服务，不在编排层复制判断。
        Order order = OrderDomainService.createOrder(orderNo, buyerId, items);

        List<OrderItem> deducted = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            boolean deductedSuccess;
            try {
                deductedSuccess = productAbility.deductStock(item.getSkuId(), item.getQuantity());
            } catch (RuntimeException exception) {
                logDeductFailure(orderNo, deducted, item, exception);
                throw exception;
            }
            if (!deductedSuccess) {
                // 能力契约承诺失败时抛异常、不返回 false；这里仍防御性处理，避免误以为扣减成功。
                BizException exception = new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE, "库存扣减失败");
                logDeductFailure(orderNo, deducted, item, exception);
                throw exception;
            }
            deducted.add(item);
        }

        try {
            Order saved = orderDomainFacade.save(order);
            return FacadeResponseMapper.toOrderResponse(saved);
        } catch (RuntimeException exception) {
            // D08-B：落库失败让原异常外抛以回滚本地事务；远程已扣库存无法回补，只能告警人工核对。
            log.error("下单落库失败，已扣库存不回补，需人工核对：orderNo={}, deducted={}, reason={}",
                    orderNo, describeDeducted(deducted), describeReason(exception), exception);
            throw exception;
        }
    }

    /** 对请求做与 client 校验注解等价的必要检查，非法时在身份/商品远程调用之前以 400 拒绝。 */
    private void validateCreateOrderRequest(CreateOrderRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "创建订单请求不能为空");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "至少一个商品");
        }
        for (OrderItemRequest item : request.getItems()) {
            if (item == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "订单项不能为空");
            }
            if (item.getSkuId() == null || item.getSkuId() <= 0) {
                // ProductAbility 要求调用方先拒绝非正 skuId，避免非法编号发往商品域。
                throw new BizException(ErrorCode.PARAM_ERROR, "SKU 编号必须为正数");
            }
            if (item.getQuantity() == null || item.getQuantity() < 1) {
                throw new BizException(ErrorCode.PARAM_ERROR, "购买数量必须大于等于 1");
            }
        }
    }

    /** 下单扣库存失败：记录已成功扣减清单、当前失败项和原因，不调用任何库存回补能力。 */
    private void logDeductFailure(String orderNo, List<OrderItem> deducted,
                                  OrderItem failedItem, RuntimeException exception) {
        log.error("下单扣减库存失败，已扣库存不回补，需人工核对：orderNo={}, deducted={}, "
                        + "failed(skuId={}, quantity={}), reason={}",
                orderNo, describeDeducted(deducted), failedItem.getSkuId(), failedItem.getQuantity(),
                describeReason(exception), exception);
    }

    /** 将已扣清单格式化为稳定的 skuId/quantity 键值对清单，便于日志检索和人工核对。 */
    private static String describeDeducted(List<OrderItem> deducted) {
        if (deducted.isEmpty()) {
            return "[]";
        }
        StringBuilder text = new StringBuilder("[");
        for (int i = 0; i < deducted.size(); i++) {
            OrderItem item = deducted.get(i);
            if (i > 0) {
                text.append(", ");
            }
            text.append("skuId=").append(item.getSkuId())
                    .append(":quantity=").append(item.getQuantity());
        }
        return text.append(']').toString();
    }

    /** 日志中的失败原因保留异常类型与消息，原异常本身作为 throwable 一并输出。 */
    private static String describeReason(Throwable throwable) {
        return throwable.getClass().getSimpleName() + ": " + throwable.getMessage();
    }

    /** 生成满足领域编号长度约束的场景内唯一订单号。 */
    private static String newOrderNo() {
        return ORDER_NO_PREFIX + UUID.randomUUID().toString().replace("-", "");
    }
}
