package com.xingyun.training.pay.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 枚举名称校验器，拒绝空白、大小写变体和未知值。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public class EnumValueValidator implements ConstraintValidator<EnumValue, String> {

    /** 初始化后只读的允许名称集合。 */
    private Set<String> names;

    /** 初始化当前字段允许的枚举名称。 */
    @Override
    public void initialize(EnumValue annotation) {
        names = Arrays.stream(annotation.value().getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** 缺失值由字段自己的必填约束处理。 */
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || names.contains(value);
    }
}
