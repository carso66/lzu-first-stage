package com.xingyun.training.pay.common.domain.constants;

/**
 * <p> @description 订单分页的查询参数和默认值。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class PageConstants {

    /** 页码参数名 */
    public static final String PARAM_PAGE = "page";
    /** 每页条数参数名 */
    public static final String PARAM_SIZE = "size";
    /** 订单状态参数名 */
    public static final String PARAM_STATUS = "status";
    /** 默认页码 */
    public static final String DEFAULT_PAGE_TEXT = "1";
    /** 默认每页条数 */
    public static final String DEFAULT_SIZE_TEXT = "10";

    private PageConstants() {
    }
}
