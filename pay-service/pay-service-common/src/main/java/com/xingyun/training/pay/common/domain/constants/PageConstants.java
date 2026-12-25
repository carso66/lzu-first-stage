package com.xingyun.training.pay.common.domain.constants;

/**
 * 分页默认值和输入边界。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public final class PageConstants {

    /** 默认页号。 */
    public static final int DEFAULT_PAGE = 1;
    /** 默认每页条数。 */
    public static final int DEFAULT_SIZE = 10;
    /** 最小页号及条数。 */
    public static final int MIN_VALUE = 1;
    /** 单页上限，避免无界查询。 */
    public static final int MAX_SIZE = 100;
    /** HTTP 查询参数默认页号。 */
    public static final String DEFAULT_PAGE_TEXT = "1";
    /** HTTP 查询参数默认条数。 */
    public static final String DEFAULT_SIZE_TEXT = "10";

    private PageConstants() {
    }
}
