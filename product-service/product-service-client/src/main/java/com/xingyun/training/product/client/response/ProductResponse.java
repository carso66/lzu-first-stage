package com.xingyun.training.product.client.response;

import com.xingyun.training.product.common.domain.dto.SkuDTO;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class ProductResponse {
    /** 商品编号。 */
    private Long id;
    /** 已规范化的商品名称。 */
    private String name;
    /** 直接所属类目编号。 */
    private Long categoryId;
    /** 商品状态名称 DRAFT/ON/OFF。 */
    private String status;
    /** 商品属性对象，不暴露数据库 JSON 文本。 */
    private Map<String, String> attributes;
    /** 完整规格集合，含禁用与零库存规格；JSON 字段形状保持原有六个规格字段。 */
    private List<SkuDTO> skus;
}
