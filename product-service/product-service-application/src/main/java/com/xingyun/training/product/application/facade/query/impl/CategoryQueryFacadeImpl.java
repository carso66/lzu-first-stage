package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 类目读操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class CategoryQueryFacadeImpl implements CategoryQueryFacade {

    /** 查询类目树。 */
    @Override
    public List<CategoryResponse> categoryTree() {
        throw new UnsupportedOperationException("待 S2 评审后实现查询类目树");
    }
}
