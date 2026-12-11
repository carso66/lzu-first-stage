package com.xingyun.training.user.server;

import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

/** 卖家注册事务集成测试。*/
@SpringBootTest
class SellerRegisterIntegrationTest {

    @Autowired
    private SellerCmdFacade sellerCmdFacade;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private SellerRepository sellerRepository;

    @Test
    void shouldRollbackAccountWhenSellerSaveFails() {
        // Arrange: 准备本次测试的注册请求。
        long suffix = Math.floorMod(System.nanoTime(), 100_000_000L);
        String account = "rollback" + suffix;

        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(account);
        request.setPassword("123456");
        request.setName("事务验证卖家");
        request.setPhone("137" + String.format("%08d", suffix));
        request.setShopName("事务验证店");

        // 定义模拟仓储的行为，暂时还没有执行注册。
        doAnswer(invocation -> {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM account WHERE account = ?",
                    Integer.class,
                    account);
            assertEquals(Integer.valueOf(1), count);

            throw new IllegalStateException("模拟卖家保存失败");
        }).when(sellerRepository).save(any(Seller.class));

        // Act: 执行注册，预期再保存卖家时发生异常。
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> sellerCmdFacade.register(request));

        // Assert： 确认触发了预定故障。
        assertEquals("模拟卖家保存失败", exception.getMessage());
        verify(sellerRepository).save(any(Seller.class));

        // 异常返回后检查数据库，账号应已回滚。
        Integer remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account WHERE account = ?",
                Integer.class,
                account);

        assertEquals(Integer.valueOf(0), remaining, "卖家保存失败后，不应保留本次新增的账号");
    }
}
