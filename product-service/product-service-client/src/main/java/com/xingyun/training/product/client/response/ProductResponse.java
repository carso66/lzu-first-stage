package com.xingyun.training.product.client.response;

import com.xingyun.training.product.common.domain.dto.sku.SkuDTO;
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
    private Long id;
    private String name;
    private Long categoryId;
    private String status;
    private Map<String, String> attributes;
    private List<SkuDTO> skus;
}
