package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.category.Category;
import java.util.List;
import java.util.function.Consumer;

/** 协调类目规则与类目仓储。 */
public interface CategoryDomainFacade {
    Category getById(Long id);

    List<Category> findAll();

    Category save(Category category);

    void update(Long id, Consumer<Category> changes);

    /** 检查同级重名，修改时可以排除当前类目。 */
    void checkSiblingName(Long parentId, String name, Long excludeId);
}
