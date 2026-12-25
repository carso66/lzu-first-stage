package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.OrderRequestConverter;
import com.xingyun.training.pay.application.converter.OrderVOConverter;
import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderPageRequestVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单 HTTP 入口：只负责路由、参数校验和 VO 转换，业务规则与事务全部交给 {@link OrderFacade}。
 *
 * <p>取消订单是技术方案的选修项，本轮不在这里映射取消路由。</p>
 */
@Tag(name = "订单接口", description = "下单、查询当前买家的订单详情与分页（取消为选修，本轮不开放）")
@RestController
@RequestMapping(OrderController.BASE_PATH)
public class OrderController {

    /** 订单接口统一前缀。 */
    public static final String BASE_PATH = "/api/orders";
    /** 分页接口静态路径；Spring 会优先匹配它而不是把 page 当作 orderNo。 */
    private static final String PAGE_PATH = "/page";
    /** 订单详情路径。 */
    private static final String DETAIL_PATH = "/{orderNo}";

    private final OrderFacade orderFacade;

    /** 只注入对外门面接口，不直接访问 Cmd/Query、仓储或跨域能力。 */
    public OrderController(OrderFacade orderFacade) {
        this.orderFacade = orderFacade;
    }

    /**
     * 创建订单：请求体校验通过后转 client DTO，由门面完成身份、计价、扣库存和本地落库。
     *
     * @param vo 下单请求 VO
     * @return 门面原始信封，data 转为订单 VO
     */
    @Operation(summary = "创建订单",
            description = "需买家 Bearer Token。items 至少一个，每个明细的 skuId 必填且 quantity≥1。"
                    + "商品名、单价快照和总额由服务端查询商品域生成，不接收客户端价格。"
                    + "未登录401；参数不合法或商品不可售400；当前买家无效403；"
                    + "库存不足409（业务码5102）；依赖服务不可用503。")
    @PostMapping
    public ApiResponse<OrderResponseVO> create(@Valid @RequestBody CreateOrderRequestVO vo) {
        ApiResponse<OrderResponse> response = orderFacade.create(
                OrderRequestConverter.INSTANCE.toRequest(vo));
        // 只转换 data，保留 client 门面的 code/message，统一成功/失败信封格式。
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                OrderVOConverter.INSTANCE.toVO(response.getData()));
    }

    /**
     * 查询订单详情：只校验路径参数格式，归属和快照读取由门面负责。
     *
     * @param orderNo 订单号
     * @return 门面原始信封，data 转为订单 VO
     */
    @Operation(summary = "查询订单详情",
            description = "需买家 Bearer Token，仅订单所属买家可查。返回下单时商品名与单价快照，"
                    + "不重新调用商品域。未登录401；非本人403；订单不存在404（业务码5001）；"
                    + "依赖服务不可用503。")
    @GetMapping(DETAIL_PATH)
    public ApiResponse<OrderResponseVO> detail(
            @Parameter(description = "订单号") @PathVariable("orderNo") String orderNo) {
        ApiResponse<OrderResponse> response = orderFacade.detail(orderNo);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                OrderVOConverter.INSTANCE.toVO(response.getData()));
    }

    /**
     * 分页查询当前买家订单：先由 @Valid 校验查询参数，再复用只读门面。
     *
     * @param vo 分页与状态参数 VO，缺省 page=1、size=10
     * @return 门面原始信封，data 转为分页订单 VO
     */
    @Operation(summary = "分页查询我的订单",
            description = "需买家 Bearer Token，只返回当前买家订单，按创建时间倒序。"
                    + "page 从1开始，size 范围1～100，缺省 page=1、size=10；非法参数400。"
                    + "status 可选，精确匹配 CREATED/PAID/CANCELLED，省略或空串不过滤。"
                    + "返回商品明细快照；/page 为静态路径，不与订单详情冲突。")
    @GetMapping(PAGE_PATH)
    public ApiResponse<PageResult<OrderResponseVO>> page(
            @Valid @ParameterObject @ModelAttribute OrderPageRequestVO vo) {
        ApiResponse<PageResult<OrderResponse>> response = orderFacade.page(
                vo.getPage(), vo.getSize(), vo.getStatus());
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                OrderVOConverter.INSTANCE.toVOPage(response.getData()));
    }
}
