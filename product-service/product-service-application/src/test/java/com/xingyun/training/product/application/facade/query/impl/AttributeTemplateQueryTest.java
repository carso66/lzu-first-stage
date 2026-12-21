package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.impl.AttributeTemplateDomainFacadeImpl;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 查询使用真实门面和转换器，验证筛选透传、空结果及一次仓储读取。 */
@ExtendWith(MockitoExtension.class)
class AttributeTemplateQueryTest {
    @Mock
    private AttributeTemplateRepository repository;
    private AttributeTemplateQueryFacadeImpl query;

    /** 读取用买家身份即可，不将写操作的 SELLER 限制照搬到查询。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        UserContext.set(new LoginUser(202L, 902L, "BUYER", "测试买家"));
        query = new AttributeTemplateQueryFacadeImpl(new AttributeTemplateDomainFacadeImpl(repository));
    }

    /** 清理线程身份；HTTP 登录校验在后续 HTTP 小块通过统一拦截器测试。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 未传类目时只查询全部一次，不再逐条加载其他聚合。 */
    @Test
    void listsAllForBuyerAndPreservesRepositoryOrder() {
        when(repository.listByCategoryId(null)).thenReturn(List.of(node(20L, 10L), node(30L, 40L)));
        List<AttributeTemplateResponse> responses = query.list(null);
        assertEquals(List.of(20L, 30L), responses.stream().map(AttributeTemplateResponse::getId).toList());
        assertEquals(List.of(10L, 40L), responses.stream().map(AttributeTemplateResponse::getCategoryId).toList());
        verify(repository).listByCategoryId(null);
        verifyNoMoreInteractions(repository);
    }

    /** 正数编号原样透传给仓储，不在应用层偷偷变成查询全部。 */
    @Test
    void passesExactCategoryFilter() {
        when(repository.listByCategoryId(10L)).thenReturn(List.of(node(20L, 10L)));
        List<AttributeTemplateResponse> responses = query.list(10L);
        assertEquals(1, responses.size());
        assertEquals(10L, responses.getFirst().getCategoryId());
        verify(repository).listByCategoryId(10L);
        verifyNoMoreInteractions(repository);
    }

    /** 未传或没有匹配的类目均为非 null 空列表，不将无模板当成 404。 */
    @Test
    void returnsEmptyListsForAllOrUnmatchedCategory() {
        when(repository.listByCategoryId(null)).thenReturn(List.of());
        when(repository.listByCategoryId(Long.MAX_VALUE)).thenReturn(List.of());
        List<AttributeTemplateResponse> all = query.list(null);
        assertNotNull(all);
        assertTrue(all.isEmpty());
        assertTrue(query.list(Long.MAX_VALUE).isEmpty());
        verify(repository).listByCategoryId(null);
        verify(repository).listByCategoryId(Long.MAX_VALUE);
        verifyNoMoreInteractions(repository);
    }

    /** 非正数筛选条件在查库前拒绝。 */
    @ParameterizedTest
    @ValueSource(longs = {0, -1, Long.MIN_VALUE})
    void rejectsNonPositiveCategoryWithoutReading(long categoryId) {
        BizException exception = assertThrows(BizException.class, () -> query.list(categoryId));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        verifyNoInteractions(repository);
    }

    /** 持久化异常不被转换为空列表，避免把损坏数据呈现为正常的“没有模板”。 */
    @Test
    void propagatesPersistenceErrorInsteadOfReturningEmptyList() {
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        when(repository.listByCategoryId(null)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> query.list(null)));
    }

    /** 构造正常模板，字段转换的全部细节由专用 Converter 测试负责。 */
    private AttributeTemplate node(Long id, Long categoryId) {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(id);
        template.setCategoryId(categoryId);
        template.setName("颜色");
        template.setOptions(List.of("红"));
        template.setSkuDimension(true);
        template.setRequired(false);
        return template;
    }
}
