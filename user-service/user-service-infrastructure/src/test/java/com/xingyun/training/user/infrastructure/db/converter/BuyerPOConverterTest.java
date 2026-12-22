package com.xingyun.training.user.infrastructure.db.converter;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.infrastructure.db.entity.BuyerPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：BuyerPOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class BuyerPOConverterTest {

    private static final long BUYER_ID = 1001L;
    private static final long ACCOUNT_ID = 2001L;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 1;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        BuyerPO nullPo = null;
        Buyer nullDomain = null;

        // Act
        Buyer domainResult = BuyerPOConverter.INSTANCE.toDomain(nullPo);
        BuyerPO poResult = BuyerPOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domainResult);
        assertNull(poResult);
    }

    @Test
    void shouldConvertPOToDomainWithAllFields() {
        // Arrange
        BuyerPO po = new BuyerPO();
        po.setId(BUYER_ID);
        po.setAccountId(ACCOUNT_ID);
        po.setName("张三");
        po.setPhone("13800000001");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());
        po.setCreatedAt(CREATED_AT);
        po.setUpdatedAt(UPDATED_AT);
        po.setVersion(VERSION);

        // Act
        Buyer domain = BuyerPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(domain);
        assertEquals(BUYER_ID, domain.getId());
        assertEquals(BUYER_ID, domain.getBuyerInfo().getBuyerId());
        assertEquals("张三", domain.getBuyerInfo().getName());
        assertEquals("13800000001", domain.getBuyerInfo().getPhone());
        assertEquals(UserStatusEnum.ENABLED, domain.getBuyerInfo().getStatus());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(),
                domain.getBuyerInfo().getCooperationStatus());
        assertEquals(ACCOUNT_ID, domain.getAccountInfo().getAccountId());
        assertEquals(CREATED_AT, domain.getCreatedAt());
        assertEquals(UPDATED_AT, domain.getUpdatedAt());
        assertEquals(VERSION, domain.getVersion());
    }

    @Test
    void shouldHandleNullFieldsWhenConvertingPOToDomain() {
        // Arrange
        BuyerPO po = new BuyerPO();
        po.setId(BUYER_ID);

        // Act
        Buyer domain = BuyerPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(domain);
        assertEquals(BUYER_ID, domain.getId());
        assertEquals(BUYER_ID, domain.getBuyerInfo().getBuyerId());
        assertNull(domain.getAccountInfo().getAccountId());
        assertNull(domain.getBuyerInfo().getName());
        assertNull(domain.getBuyerInfo().getPhone());
        assertNull(domain.getBuyerInfo().getStatus());
        assertNull(domain.getBuyerInfo().getCooperationStatus());
    }

    @Test
    void shouldThrowStatusInvalidWhenConvertingPOWithUnknownStatus() {
        // Arrange
        BuyerPO po = new BuyerPO();
        po.setId(BUYER_ID);
        po.setStatus(99);

        // Act
        BizException ex = assertThrows(BizException.class, () -> BuyerPOConverter.INSTANCE.toDomain(po));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldConvertDomainToPOWithAllFields() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(BUYER_ID);
        buyer.setCreatedAt(CREATED_AT);
        buyer.setUpdatedAt(UPDATED_AT);
        buyer.setVersion(VERSION);
        buyer.getAccountInfo().setAccountId(ACCOUNT_ID);
        buyer.getBuyerInfo().setBuyerId(BUYER_ID);
        buyer.getBuyerInfo().setName("李四");
        buyer.getBuyerInfo().setPhone("13900000002");
        buyer.getBuyerInfo().setStatus(UserStatusEnum.DISABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.TERMINATED.getCode());

        // Act
        BuyerPO po = BuyerPOConverter.INSTANCE.toPO(buyer);

        // Assert
        assertNotNull(po);
        assertEquals(BUYER_ID, po.getId());
        assertEquals(ACCOUNT_ID, po.getAccountId());
        assertEquals("李四", po.getName());
        assertEquals("13900000002", po.getPhone());
        assertEquals(UserStatusEnum.DISABLED.getCode(), po.getStatus());
        assertEquals(CooperationStatusEnum.TERMINATED.getCode(), po.getCooperationStatus());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
    }

    @Test
    void shouldHandleNullNestedObjectsAndNullStatusWhenConvertingDomainToPO() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(BUYER_ID);
        buyer.setCreatedAt(CREATED_AT);
        buyer.setUpdatedAt(UPDATED_AT);
        buyer.setVersion(VERSION);
        buyer.setAccountInfo(null);
        buyer.setBuyerInfo(null);

        // Act
        BuyerPO po = BuyerPOConverter.INSTANCE.toPO(buyer);

        // Assert
        assertNotNull(po);
        assertEquals(BUYER_ID, po.getId());
        assertEquals(CREATED_AT, po.getCreatedAt());
        assertEquals(UPDATED_AT, po.getUpdatedAt());
        assertEquals(VERSION, po.getVersion());
        assertNull(po.getAccountId());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getStatus());
        assertNull(po.getCooperationStatus());
    }

    @Test
    void shouldConvertStatusUsingDefaultMethods() {
        // Arrange
        Integer enabledStatus = UserStatusEnum.ENABLED.getCode();
        Integer disabledStatus = UserStatusEnum.DISABLED.getCode();

        // Act
        UserStatusEnum enabled = BuyerPOConverter.INSTANCE.toStatus(enabledStatus);
        UserStatusEnum disabled = BuyerPOConverter.INSTANCE.toStatus(disabledStatus);
        UserStatusEnum nullStatus = BuyerPOConverter.INSTANCE.toStatus(null);
        Integer enabledCode = BuyerPOConverter.INSTANCE.fromStatus(UserStatusEnum.ENABLED);
        Integer disabledCode = BuyerPOConverter.INSTANCE.fromStatus(UserStatusEnum.DISABLED);
        Integer nullCode = BuyerPOConverter.INSTANCE.fromStatus(null);

        // Assert
        assertEquals(UserStatusEnum.ENABLED, enabled);
        assertEquals(UserStatusEnum.DISABLED, disabled);
        assertNull(nullStatus);
        assertEquals(1, enabledCode);
        assertEquals(0, disabledCode);
        assertNull(nullCode);
    }
}
