package com.xingyun.training.product.common.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * <p> @description 分页结果。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {
    /** 当前页数据。 */
    private List<T> list;
    /** 匹配记录总数。 */
    private long total;
    /** 页码。 */
    private int page;
    /** 每页条数。 */
    private int size;

    /** 使用查询结果及分页信息构造当前页。 */
    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        return new PageResult<>(list, total, page, size);
    }
}
