package com.xingyun.training.pay.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字符串必须是指定枚举的精确名称；null 由 NotNull/NotBlank 单独约束。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumValueValidator.class)
public @interface EnumValue {

    /** 允许值的枚举来源。 */
    Class<? extends Enum<?>> value();
    /** 统一校验提示。 */
    String message() default "枚举值非法";
    /** 校验分组。 */
    Class<?>[] groups() default {};
    /** 校验附加元数据。 */
    Class<? extends Payload>[] payload() default {};
}
