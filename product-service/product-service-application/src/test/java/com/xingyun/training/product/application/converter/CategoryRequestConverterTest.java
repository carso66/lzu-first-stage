package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 直接调用真实 MapStruct 转换器，确认创建与修改契约不会混用默认值。 */
class CategoryRequestConverterTest {

    /** 修改转换逐一复制所有字段，0 值和原始名称留给后续用例处理。 */
    @Test
    void copiesAllUpdateFieldsIncludingZeroValues() {
        // Arrange：顶级父编号、排序归零和禁用都不是“没传”。
        CategoryUpdateRequestVO vo = new CategoryUpdateRequestVO();
        vo.setParentId(0L);
        vo.setName(" 新类目 ");
        vo.setSort(0);
        vo.setStatus(0);

        // Act：转换器只映射字段，不负责业务规范化。
        CategoryUpdateRequest request = CategoryRequestConverter.INSTANCE.toRequest(vo);

        // Assert：字段完整保留，输入对象未被改变。
        assertEquals(0L, request.getParentId());
        assertEquals(" 新类目 ", request.getName());
        assertEquals(0, request.getSort());
        assertEquals(0, request.getStatus());
        assertEquals(" 新类目 ", vo.getName());
    }

    /** 全部字段为 null 时，不填入新增接口的父编号、排序或状态默认值。 */
    @Test
    void preservesNullUpdateFields() {
        // Arrange：HTTP 空对象绑定成字段均为 null 的 VO。
        CategoryUpdateRequestVO vo = new CategoryUpdateRequestVO();

        // Act：转换为空修改请求。
        CategoryUpdateRequest request = CategoryRequestConverter.INSTANCE.toRequest(vo);

        // Assert：空对象仍是有效的“保持原值”，不能被变成移动到顶级。
        assertNotNull(request);
        assertNull(request.getParentId());
        assertNull(request.getName());
        assertNull(request.getSort());
        assertNull(request.getStatus());
    }

    /** 空修改源对象返回 null，不虚构请求。 */
    @Test
    void returnsNullForNullUpdateSource() {
        // Arrange：显式类型消除重载方法对 null 字面量的歧义。
        CategoryUpdateRequestVO vo = null;

        // Act + Assert：真实生成实现的空分支。
        assertNull(CategoryRequestConverter.INSTANCE.toRequest(vo));
    }

    /** 新增转换保持原行为，新增重载不会影响创建字段。 */
    @Test
    void copiesAllCreateFields() {
        // Arrange：为既有转换准备所有字段。
        CategoryCreateRequestVO vo = new CategoryCreateRequestVO();
        vo.setParentId(10L);
        vo.setName(" 创建类目 ");
        vo.setSort(5);
        vo.setStatus(1);

        // Act：调用原来的新增重载。
        CategoryCreateRequest request = CategoryRequestConverter.INSTANCE.toRequest(vo);

        // Assert：创建请求映射完整，没有受修改重载影响。
        assertEquals(10L, request.getParentId());
        assertEquals(" 创建类目 ", request.getName());
        assertEquals(5, request.getSort());
        assertEquals(1, request.getStatus());
    }

    /** 新增的空源行为同样保持不变。 */
    @Test
    void returnsNullForNullCreateSource() {
        // Arrange：只验证转换行为，不将 null 作为合法创建用例输入。
        CategoryCreateRequestVO vo = null;

        // Act + Assert：原转换仍返回 null。
        assertNull(CategoryRequestConverter.INSTANCE.toRequest(vo));
    }
}
