package com.xingyun.training.product.common.exception;

/**
 * <p> @description 商品服务的通用响应码和业务错误码。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public enum ProductServiceErrorCode {

    /** 操作成功。 */
    SUCCESS(0, "成功"),
    /** 参数非法（如价格、库存或状态值非法），或业务前置校验失败。 */
    PARAM_ERROR(400, "参数错误"),
    /** 未登录，或登录凭证无效、过期。 */
    UNAUTHORIZED(401, "未登录或登录已过期"),
    /** 无操作权限，如发布商品时当前账号没有有效卖家资格。 */
    FORBIDDEN(403, "无权限"),
    /** 资源不存在。 */
    NOT_FOUND(404, "资源不存在"),
    /** 数据冲突，如同一类目下属性模板名称重复。 */
    CONFLICT(409, "资源冲突"),
    /** 未预期的系统异常。 */
    INTERNAL_ERROR(500, "系统异常"),

    /** 目标类目或指定的父类目不存在。 */
    CATEGORY_NOT_FOUND(4001, "类目不存在"),
    /** 同一父类目下出现同名类目。 */
    CATEGORY_NAME_EXISTS(4002, "同级类目重名"),
    /** 修改父类目会形成环，或现有父链中已存在环。 */
    CATEGORY_CYCLE(4003, "类目不能成环"),
    /** 发布或上架商品时，必填属性缺失或属性值为空白。 */
    ATTRIBUTE_REQUIRED(4004, "必填属性缺失"),

    /** 目标商品不存在。 */
    PRODUCT_NOT_FOUND(4101, "商品不存在"),

    /** 查询或扣减库存时，目标 SKU 不存在。 */
    SKU_NOT_FOUND(4201, "SKU 不存在"),
    /** 扣减库存时，库存不足或规格不可售。 */
    STOCK_NOT_ENOUGH(4202, "库存不足");

    /** 返回给调用方的响应码。 */
    private final int code;
    /** 默认响应文案。 */
    private final String message;

    ProductServiceErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 获取响应码。 */
    public int getCode() {
        return code;
    }

    /** 获取默认响应文案。 */
    public String getMessage() {
        return message;
    }
}
