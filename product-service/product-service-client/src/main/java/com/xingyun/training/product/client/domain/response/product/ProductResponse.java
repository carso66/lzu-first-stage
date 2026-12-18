package com.xingyun.training.product.client.domain.response.product;

import com.xingyun.training.product.common.domain.dto.product.SkuDTO;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品响应。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class ProductResponse {

    /** 主键。 */
    private Long id;

    /** 名称。 */
    private String name;

    /** 所属类目 ID。 */
    private Long categoryId;

    /** 商品状态，DRAFT、ON 或 OFF。 */
    private String status;

    /** 属性名与属性值。 */
    private Map<String, String> attributes;

    /** 销售规格列表。 */
    private List<SkuDTO> skus;
}
