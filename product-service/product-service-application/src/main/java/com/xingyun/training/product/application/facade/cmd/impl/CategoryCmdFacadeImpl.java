package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.concurrent.locks.ReentrantLock;

/**
 * <p> @description 类目写操作门面实现：改父级使用 SERIALIZABLE 事务并有界重试。
 * <p> 单实例内用可重入锁避免 H2 等不实现可串行化写偏斜检测的数据库漏检；
 * 多实例依赖数据库 SERIALIZABLE 隔离与冲突重试兜底。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private static final int MAX_UPDATE_ATTEMPTS = 5;

    private final CategoryDomainFacade categoryDomainFacade;
    private final TransactionTemplate serializableTransaction;
    private final ReentrantLock updateLock = new ReentrantLock(true);

    public CategoryCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                 PlatformTransactionManager transactionManager) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.serializableTransaction = new TransactionTemplate(transactionManager);
        this.serializableTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
    }

    /** 新增类目。 */
    @Override
    public CategoryResponse create(CategoryCreateRequest request) {
        Category category = categoryDomainFacade.create(request.getName(), request.getParentId(), request.getSort());
        return CategoryConverter.INSTANCE.toResponse(category);
    }

    /** 修改类目：每次重试都在全新序列化事务中从最新父链重新校验。 */
    @Override
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        CommonStatus status = request.getStatus() == null ? null : CommonStatus.from(request.getStatus());
        updateLock.lock();
        try {
            for (int attempt = 1; attempt <= MAX_UPDATE_ATTEMPTS; attempt++) {
                try {
                    Category category = serializableTransaction.execute(tx ->
                            categoryDomainFacade.update(id, request.getParentId(), request.getName(),
                                    request.getSort(), status));
                    return CategoryConverter.INSTANCE.toResponse(category);
                } catch (RuntimeException e) {
                    if (!isRetryableConcurrencyFailure(e) || attempt == MAX_UPDATE_ATTEMPTS) {
                        throw e;
                    }
                }
            }
            throw new IllegalStateException("unreachable");
        } finally {
            updateLock.unlock();
        }
    }

    private boolean isRetryableConcurrencyFailure(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof ConcurrencyFailureException || current instanceof TransientDataAccessException) {
                return true;
            }
            if (current instanceof SQLException sqlException) {
                String state = sqlException.getSQLState();
                int code = sqlException.getErrorCode();
                if ((state != null && state.startsWith("40")) || code == 40001 || code == 90131) {
                    return true;
                }
            }
        }
        return false;
    }
}
