package com.xingyun.training.pay.infrastructure.db.repository;

import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.model.BaseEntity;

/**
 * 仓储内部的新增和公共字段保护，不包含计价或状态机业务规则。
 * @author 郭子杰
 * @date 2026-12-25
 */
final class RepositorySupport {

    /** 固定锁定子句，不能来自用户输入。 */
    static final String FOR_UPDATE = "FOR UPDATE";

    private RepositorySupport() {
    }

    static void requireBusinessNo(String businessNo) {
        if (businessNo == null || businessNo.isBlank()
                || businessNo.length() > PayApiConstants.BUSINESS_NO_MAX_LENGTH) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
    }

    static void requireNew(BaseEntity entity) {
        if (entity == null || entity.getId() != null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
    }

    static void initialize(BaseEntity entity, long now) {
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(now);
        }
        if (entity.getUpdatedAt() == null) {
            entity.setUpdatedAt(now);
        }
        if (entity.getVersion() == null) {
            entity.setVersion(BaseEntity.INITIAL_VERSION);
        }
    }
}
