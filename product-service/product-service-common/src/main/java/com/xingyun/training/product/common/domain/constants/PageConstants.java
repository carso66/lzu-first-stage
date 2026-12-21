package com.xingyun.training.product.common.domain.constants;

/** 商品域分页约定：沿用用户域的默认值，增加负责人确认的每页上限。 */
public final class PageConstants {
    /** 缺省从第一页开始；显式传入非正数不自动纠正。 */
    public static final int DEFAULT_PAGE = 1;

    /** 缺省每页十条。 */
    public static final int DEFAULT_SIZE = 10;

    /** 每页最多一百条，超过上限返回参数错误，不能静默截断。 */
    public static final int MAX_SIZE = 100;

    /** 常量类不需要创建实例。 */
    private PageConstants() {
    }
}
