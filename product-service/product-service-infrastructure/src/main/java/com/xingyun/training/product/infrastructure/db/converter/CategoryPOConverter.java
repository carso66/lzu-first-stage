package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 类目领域对象与数据库持久化对象的双向转换器。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    /** MapStruct 生成的转换器实例，由仓储直接使用。 */
    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    /**
     * 将待保存的类目领域对象转换为持久化对象。
     *
     * @param category 类目领域对象
     * @return 对应的持久化对象，入参为空时返回空
     */
    CategoryPO toPO(Category category);

    /**
     * 将数据库查询得到的持久化对象转换为类目领域对象。
     *
     * @param po 类目持久化对象
     * @return 对应的领域对象，入参为空时返回空
     */
    Category toDomain(CategoryPO po);

    /**
     * 将领域启停状态转换为数据库状态码。
     *
     * @param status 领域启停状态
     * @return 对应的数据库状态码，空状态保留为空
     */
    default Integer toStatusCode(CommonStatus status) {
        return status == null ? null : status.getCode();
    }

    /**
     * 将数据库状态码转换为领域启停状态。
     *
     * @param code 数据库状态码
     * @return 对应的领域状态，空状态保留为空
     */
    default CommonStatus toDomainStatus(Integer code) {
        return code == null ? null : CommonStatus.from(code);
    }
}
