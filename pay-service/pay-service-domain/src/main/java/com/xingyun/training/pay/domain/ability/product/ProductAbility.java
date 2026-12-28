package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.domain.valueobject.SkuInfo;

/**
 * 商品域外部能力契约；第8步通过 Proxy 实现，不在领域层依赖 Feign 或 HTTP DTO。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface ProductAbility {

    /**
     * 组合 SKU 与所属商品信息，price 为 Long 分，名称取商品详情。
     * status 归一为商品 ON 且 SKU 启用时1，否则0；stock 仅用于预检。
     * 资源缺失抛 NOT_FOUND，上游故障或结构异常抛 INTERNAL_ERROR，不返回 null。
     * @param skuId 正规格编号
     * @return Pay 自己的商品信息快照候选值
     */
    SkuInfo getSku(Long skuId);

    /**
     * 按稳定编号扣减合并后的数量；同内容重放必须沿用原编号。
     * 明确成功才返回 true，业务拒绝抛对应 BizException；超时和未知结果不能降级为 false。
     * 4202 转 STOCK_NOT_ENOUGH，4204 编号冲突保留冲突语义，不能换新编号自动重扣。
     * @param skuId 正规格编号
     * @param quantity 正整数数量
     * @param deductRequestId 原样传递的1～128位字母、数字、下划线、连字符编号
     * @return HTTP成功、业务码0且 data=true 才确认成功
     */
    boolean deductStock(Long skuId, int quantity, String deductRequestId);

    /**
     * 按原 SKU、原整笔数量、原编号回补；商品已下架也允许，重复回补不重复加库存。
     * 沿用原买家身份，缺失记录4203、冲突4204及溢出4205不能误报库存不足或成功。
     * @param skuId 原扣减规格编号
     * @param quantity 原整笔扣减数量，不支持部分回补
     * @param deductRequestId 原始扣减编号，禁止为历史无编号扣减伪造编号
     * @return 仅明确成功返回 true，拒绝或未知结果以异常保留给补偿流程
     */
    boolean restoreStock(Long skuId, int quantity, String deductRequestId);
}
