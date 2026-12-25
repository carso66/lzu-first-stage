package com.xingyun.training.pay.common.domain.constants;

// W3 本轮第 2 步新增。集中声明订单分页的参数名和默认值。
// @author 唐荣君
// @date 2026-12-25
public final class PageConstants {

    // 页码参数名
    public static final String PARAM_PAGE = "page";
    // 每页条数参数名
    public static final String PARAM_SIZE = "size";
    // 可选的订单状态参数名
    public static final String PARAM_STATUS = "status";
    // 供请求注解使用的默认页码
    public static final String DEFAULT_PAGE_TEXT = "1";
    // 供请求注解使用的默认每页条数
    public static final String DEFAULT_SIZE_TEXT = "10";

    private PageConstants() {
    }
}
