package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.seller.CurrentSellerResponseVO;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 使用真实静态 MapStruct 实例验证 HTTP VO 转换，不启动 Spring。 */
class CurrentSellerVOConverterTest {

    /** 两种编号不同也必须各自准确转换，不得交换或使用同一个编号。 */
    @Test
    void copiesBothIdentityFields() {
        // Arrange：两个编号属于不同聚合。
        CurrentSellerResponse response = new CurrentSellerResponse();
        response.setAccountId(10L);
        response.setSellerId(200L);

        // Act：调用实际生成的转换实现。
        CurrentSellerResponseVO vo = SellerVOConverter.INSTANCE.toCurrentVO(response);

        // Assert：字段一一对应。
        assertEquals(10L, vo.getAccountId());
        assertEquals(200L, vo.getSellerId());
    }

    /** null 输入按既有转换约定返回 null，不凭空创建身份。 */
    @Test
    void returnsNullForNullInput() {
        // Arrange / Act：单独验证转换边界，不代表业务允许空身份。
        CurrentSellerResponseVO vo = SellerVOConverter.INSTANCE.toCurrentVO(null);

        // Assert：有效性判断仍属于查询和领域规则。
        assertNull(vo);
    }

    /** 缺失字段保持缺失，不使用另一个编号进行回退。 */
    @Test
    void doesNotInventMissingIdentityFields() {
        // Arrange：这种响应不会通过正常领域校验，仅验证转换器不擅自补值。
        CurrentSellerResponse response = new CurrentSellerResponse();
        response.setAccountId(10L);

        // Act：只转换已经存在的字段。
        CurrentSellerResponseVO vo = SellerVOConverter.INSTANCE.toCurrentVO(response);

        // Assert：不能将账号编号复制为卖家编号。
        assertEquals(10L, vo.getAccountId());
        assertNull(vo.getSellerId());
    }
}
