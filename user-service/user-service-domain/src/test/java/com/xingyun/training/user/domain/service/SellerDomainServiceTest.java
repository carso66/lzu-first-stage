package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 卖家领域服务的单元测试：直接调用方法，不启动 Spring，也不连接数据库。
 */
class SellerDomainServiceTest {

    @Test
    void updateProfileKeepsOmittedAndBlankFields() {
        Seller seller = SellerDomainService.create(new Account(), "原姓名", "13800000001", "原店铺");
        SellerDomainService.updateProfile(seller, null, " ", "新店铺");
        assertEquals("原姓名", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("新店铺", seller.getSellerInfo().getShopName());
    }

    @Test
    void updateProfileChangesAllProvidedFields() {
        Seller seller = new Seller();
        SellerDomainService.updateProfile(seller, "新姓名", "13900000001", "新店铺");
        assertEquals("新姓名", seller.getSellerInfo().getName());
        assertEquals("13900000001", seller.getSellerInfo().getPhone());
        assertEquals("新店铺", seller.getSellerInfo().getShopName());
        SellerDomainService.assertEnabled(
                SellerDomainService.create(new Account(), "张三", "13800000001", "店铺"));
    }

    @Test
    void createShouldReturnEnabledSeller() {
        // Arrange（准备）：构造创建卖家时需要的账号。
        Account account = new Account();
        account.setId(5L);
        account.getAccountInfo().setAccountId(5L);

        // Act（执行）：调用需要测试的方法。
        Seller seller = SellerDomainService.create(account, "张三", "13800000001", "测试店铺");

        // Assert（检查）：实际结果应该与预期一致。
        assertEquals("张三", seller.getSellerInfo().getName());
        assertEquals("13800000001", seller.getSellerInfo().getPhone());
        assertEquals("测试店铺", seller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.ENABLED, seller.getSellerInfo().getStatus());
        assertEquals(5L, seller.getAccountInfo().getAccountId());
        // assertSame 检查两处引用的是同一个账号信息对象。
        assertSame(account.getAccountInfo(), seller.getAccountInfo());
    }

    @Test
    void disabledSellerShouldBeRejected() {
        // Arrange（准备）：构造一个被禁用的卖家。
        Seller seller = new Seller();
        seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);

        // Act（执行）：assertThrows 会执行里面的代码，并检查是否抛出指定异常。
        BizException exception = assertThrows(BizException.class,
                () -> SellerDomainService.assertEnabled(seller));

        // Assert（检查）：不仅要抛异常，错误码也要正确。
        assertEquals(UserServiceErrorCode.SELLER_DISABLED.getCode(), exception.getCode());
    }
}
