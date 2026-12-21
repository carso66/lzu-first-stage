package com.xingyun.training.product.common.domain.constants;

/**
 * 商品及内部 SKU 的字段边界，与发布方案和数据库长度保持一致。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public final class ProductConstants {

    /** 商品名称去首尾空格后的最大长度。 */
    public static final int MAX_NAME_LENGTH = 128;

    /** 可选规格描述的最大长度；不解析或自动生成规格组合。 */
    public static final int MAX_SPEC_LENGTH = 128;

    private ProductConstants() {
    }
}
