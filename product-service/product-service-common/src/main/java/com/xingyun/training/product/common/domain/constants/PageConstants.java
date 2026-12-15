package com.xingyun.training.product.common.domain.constants;

/**
 * <p> @description 分页常量，避免 Controller/Facade 中散落魔法值。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class PageConstants {

    /** 默认页码 */
    public static final int DEFAULT_PAGE = 1;
    /** 默认每页条数 */
    public static final int DEFAULT_SIZE = 10;
    /** 页码参数名 */
    public static final String PARAM_PAGE = "page";
    /** 每页条数参数名 */
    public static final String PARAM_SIZE = "size";
    /** 关键字参数名 */
    public static final String PARAM_KEYWORD = "keyword";
    /** 状态参数名 */
    public static final String PARAM_STATUS = "status";
    /** 类目筛选参数名 */
    public static final String PARAM_CATEGORY_ID = "categoryId";
    /** 默认页码（注解字符串） */
    public static final String DEFAULT_PAGE_TEXT = "1";
    /** 默认每页条数（注解字符串） */
    public static final String DEFAULT_SIZE_TEXT = "10";
    /** 每页条数下限 */
    public static final int MIN_SIZE = 1;
    /** 每页条数上限 */
    public static final int MAX_SIZE = 100;

    private PageConstants() {
    }
}
