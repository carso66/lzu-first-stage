package com.xingyun.training.user.server;

import com.xingyun.training.user.application.facade.cmd.BuyerCmdFacade;
import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** 卖家真实仓储查询集成测试。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w1_seller_repository_test;"
            + "MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
@ActiveProfiles("local")
@Transactional
class SellerRepositoryIntegrationTest {

    @Autowired
    private BuyerCmdFacade buyerCmdFacade;
    @Autowired
    private SellerCmdFacade sellerCmdFacade;
    @Autowired
    private SellerRepository sellerRepository;

    /** 按照关联账号编号查询，不应误用卖家主键。*/
    @Test
    void shouldFindSellerByAccountInsteadOfSellerId() {
        // Arrange：先创建买家，按照账号编号和卖家编号错开。
        RegisterBuyerRequest buyerRequest = new RegisterBuyerRequest();
        buyerRequest.setAccount("w1querybuyer");
        buyerRequest.setPassword("123456");
        buyerRequest.setName("仓储验证买家");
        buyerRequest.setPhone("13800001701");
        buyerCmdFacade.register(buyerRequest);

        RegisterSellerRequest sellerRequest = new RegisterSellerRequest();
        sellerRequest.setAccount("w1queryseller");
        sellerRequest.setPassword("123456");
        sellerRequest.setName("仓储验证卖家");
        sellerRequest.setPhone("13900001702");
        sellerRequest.setShopName("仓储查询验收店");
        SellerResponse registered = sellerCmdFacade.register(sellerRequest);
        assertNotEquals(registered.getSellerId(), registered.getAccountId(),
                "测试前提：卖家编号与账号编号必须不同");

        // Act: 调用真实仓储，执行 account_id 查询。
        Seller actual = sellerRepository.findByAccountId(registered.getAccountId())
                .orElseThrow(() -> new AssertionError("应按账号编号查到卖家"));

        // Assert: 同时核对身份关联、业务字段和持久化转换
        assertEquals(registered.getSellerId(), actual.getId());
        assertEquals(registered.getSellerId(), actual.getSellerInfo().getSellerId());
        assertEquals(registered.getAccountId(), actual.getAccountInfo().getAccountId());
        assertEquals("仓储验证卖家", actual.getSellerInfo().getName());
        assertEquals("仓储查询验收店", actual.getSellerInfo().getShopName());
        assertEquals("13900001702", actual.getSellerInfo().getPhone());
        assertEquals(UserStatusEnum.ENABLED, actual.getSellerInfo().getStatus());
    }

    /** 无匹配记录时，仓储返回空结果 */
    @Test
    void shouldReturnEmptyWhenAccountHasNoSeller() {
        // Arrange: 专用测试库不会生成这个账号编号。
        Long missingAccountId = Long.MAX_VALUE;

        // Act
        var result = sellerRepository.findByAccountId(missingAccountId);

        // Assert
        assertTrue(result.isEmpty());
    }
}
