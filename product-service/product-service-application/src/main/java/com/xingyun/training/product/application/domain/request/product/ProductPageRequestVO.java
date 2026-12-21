package com.xingyun.training.product.application.domain.request.product;

import com.xingyun.training.product.common.domain.constants.PageConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 商品分页的 HTTP 查询参数；省略页码使用默认值，显式空值或非法值拒绝。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
@Schema(description = "商品分页查询参数，使用 URL 查询参数传入，无请求体")
public class ProductPageRequestVO {
    /** 仅省略参数时使用第一页，不纠正客户端传入的非法页码。 */
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须为正整数")
    @Schema(description = "页码，从1开始", defaultValue = "1", example = "1")
    private Integer page = PageConstants.DEFAULT_PAGE;

    /** 与应用/仓储共用已确认上限，不通过静默截断处理越界。 */
    @NotNull(message = "每页条数不能为空")
    @Min(value = 1, message = "每页条数必须为正整数")
    @Max(value = PageConstants.MAX_SIZE, message = "每页条数不能超过100")
    @Schema(description = "每页条数，范围1～100", defaultValue = "10", example = "10")
    private Integer size = PageConstants.DEFAULT_SIZE;

    /** 保留原始文本，由 Query 统一去首尾空格；空白不筛选。 */
    @Schema(description = "商品名关键词，去首尾空格后匹配；空白不筛选", example = "纯棉")
    private String keyword;

    /** 状态解析复用 Query；空串、空白、错误大小写均返回400。 */
    @Schema(description = "省略时不过滤；传入时须精确为DRAFT、ON或OFF",
            allowableValues = {"DRAFT", "ON", "OFF"})
    private String status;

    /** 直接类目精确筛选，不包含子类；不存在的正编号返回空页。 */
    @Positive(message = "类目编号必须为正整数")
    @Schema(description = "可选正整数直接类目编号，不展开子树；不存在返回空页", example = "10")
    private Long categoryId;
}
