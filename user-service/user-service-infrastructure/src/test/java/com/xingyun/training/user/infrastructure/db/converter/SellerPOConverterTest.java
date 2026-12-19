package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 数据库存储转换：保留原始手机号、账号关联及基础字段。 */
class SellerPOConverterTest {
    @Test
    void roundTripPreservesPersistenceFields() {
        SellerPO po = new SellerPO();
        po.setId(1L);
        po.setAccountId(2L);
        po.setName("张三");
        po.setPhone("13800000001");
        po.setShopName("测试店铺");
        po.setStatus(1);
        po.setCreatedAt(100L);
        po.setUpdatedAt(200L);
        po.setVersion(0);
        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);
        assertEquals(1L, seller.getSellerInfo().getSellerId());
        assertEquals(2L, seller.getAccountInfo().getAccountId());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        SellerPO restored = SellerPOConverter.INSTANCE.toPO(seller);
        assertEquals(po.getId(), restored.getId());
        assertEquals(po.getAccountId(), restored.getAccountId());
        assertEquals(po.getName(), restored.getName());
        assertEquals(po.getPhone(), restored.getPhone());
        assertEquals(po.getShopName(), restored.getShopName());
        assertEquals(po.getStatus(), restored.getStatus());
        assertEquals(po.getCreatedAt(), restored.getCreatedAt());
        assertEquals(po.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(po.getVersion(), restored.getVersion());
    }

    @Test
    void nullInputAndNullStatusStayNull() {
        assertNull(SellerPOConverter.INSTANCE.toDomain(null));
        assertNull(SellerPOConverter.INSTANCE.toPO(null));
        assertNull(SellerPOConverter.INSTANCE.toDomain(new SellerPO()).getSellerInfo().getStatus());
        assertNull(SellerPOConverter.INSTANCE.toPO(new Seller()).getStatus());
    }

    @Test
    void disabledStatusMapsBothWays() {
        SellerPO po = new SellerPO();
        po.setStatus(0);
        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);
        assertEquals(UserStatusEnum.DISABLED, seller.getSellerInfo().getStatus());
        assertEquals(0, SellerPOConverter.INSTANCE.toPO(seller).getStatus());
    }

    @Test
    void invalidDatabaseStatusIsRejected() {
        SellerPO po = new SellerPO();
        po.setStatus(9);
        BizException exception = assertThrows(BizException.class,
                () -> SellerPOConverter.INSTANCE.toDomain(po));
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
    }
}
