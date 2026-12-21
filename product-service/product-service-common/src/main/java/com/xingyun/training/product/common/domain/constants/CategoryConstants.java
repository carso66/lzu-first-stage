package com.xingyun.training.product.common.domain.constants;

/**
 * 类目相关变量
 *
 * @author 令小刚
 * @data 2026-12-15
 */
public final class CategoryConstants {  // 这个 final 代表这个类不能被继承

    /** 顶级类目的父编号 **/
    public static final long ROOT_PARENT_ID = 0L;  // 字段上的 final 赋值后不能被重新赋值

    /** 顶级类目的层级。 **/
    public static final int ROOT_LEVEL = 1;

    /** 默认排序值 **/
    public static final int DEFAULT_SORT = 0;

    /** 类目名称最大长度，与 category.name 字段及接口约定保持一致。 */
    public static final int MAX_NAME_LENGTH = 64;

    private CategoryConstants() {

    }
}
