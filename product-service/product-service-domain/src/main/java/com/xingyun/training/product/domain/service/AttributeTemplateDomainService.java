package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.AttributeTemplateConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.ArrayList;
import java.util.List;

/** 属性模板的纯领域规则，不读取登录上下文，不查数据库，也不调用其他服务。 */
public final class AttributeTemplateDomainService {

    /** 静态规则无需创建实例。 */
    private AttributeTemplateDomainService() {
    }

    /**
     * 基于调用方已查到的类目创建模板；不修改输入类目或可选值列表。
     * 类目只要求存在，不附加启用限制；重名和权限由外层通过仓储、登录组件检查。
     *
     * @param category 已加载的所属类目，不存在时传 null 并报类目不存在
     * @param name 属性名称，去首尾空格后须为 1～64 字符
     * @param options 可选值；null 按空列表处理，提供时复制保存，不额外规范化或校验成员
     * @param skuDimension 是否规格维度；null 按 false 处理
     * @param required 是否必填；null 按 false 处理
     * @return 未持久化的属性模板，编号、时间和版本由后续仓储保存时回填
     */
    public static AttributeTemplate create(Category category, String name, List<String> options,
                                           Boolean skuDimension, Boolean required) {
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getId() == null || category.getId() <= 0 || name == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        String normalizedName = name.trim();
        if (normalizedName.isBlank()
                || normalizedName.length() > AttributeTemplateConstants.MAX_NAME_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(category.getId());
        template.setName(normalizedName);
        // 防御性复制：调用方后续修改原 List，不会悄悄改变已经构造的模板。
        // 不使用 List.copyOf，避免暗中加入“可选值不能含 null”的未确认限制。
        template.setOptions(options == null ? new ArrayList<>() : new ArrayList<>(options));
        template.setSkuDimension(Boolean.TRUE.equals(skuDimension));
        template.setRequired(Boolean.TRUE.equals(required));
        return template;
    }
}
