package com.xingyun.training.product.client.request;

import com.xingyun.training.product.common.domain.constants.PageConstants;
import lombok.Data;

/**
 * <p> @description 商品分页查询请求：条件全部放在请求体，便于扩展筛选与排序。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductPageRequest {

    /** 页码，从 1 开始 */
    private int page = PageConstants.DEFAULT_PAGE;
    /** 每页条数 */
    private int size = PageConstants.DEFAULT_SIZE;
    /** 商品名关键字，模糊匹配，可空 */
    private String keyword;
    /** 商品状态码：DRAFT / ON / OFF，可空表示不过滤 */
    private String status;
    /** 所属类目 id，可空表示不过滤 */
    private Long categoryId;
}
