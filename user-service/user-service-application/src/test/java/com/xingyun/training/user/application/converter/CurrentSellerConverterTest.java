package com.xingyun.training.user.application.converter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 当前身份的真实 MapStruct 转换与最小 JSON 字段测试，不 Mock 转换器。 */
class CurrentSellerConverterTest {

    /** 即使源对象包含个人资料和时间等字段，身份响应也只能输出两个编号。 */
    @Test
    void mapsAndSerializesOnlyIdentityFields() {
        // Arrange：两种主键不同，源对象另带不应出现在响应中的资料。
        Seller seller = sellerWithIdentity();
        seller.getSellerInfo().setName("测试卖家");
        seller.getSellerInfo().setPhone("13800000001");
        seller.getSellerInfo().setShopName("测试店铺");
        seller.getAccountInfo().setAccount("seller10");
        seller.setUpdatedAt(1000L);
        seller.setVersion(2);

        // Act：调用真实生成的转换器，再通过真实 Jackson 序列化模型观察输出字段。
        CurrentSellerResponse response = SellerConverter.INSTANCE.toCurrentResponse(seller);
        JsonNode json = new ObjectMapper().valueToTree(response);
        Set<String> fieldNames = new HashSet<>();
        json.fieldNames().forEachRemaining(fieldNames::add);

        // Assert：既不混淆编号，也不夹带手机号、店铺、账号名称或元数据。
        assertEquals(10L, response.getAccountId());
        assertEquals(200L, response.getSellerId());
        assertEquals(Set.of("accountId", "sellerId"), fieldNames);
        assertEquals(10L, json.get("accountId").longValue());
        assertEquals(200L, json.get("sellerId").longValue());
    }

    /** 转换器遵循已有约定：null 源对象返回 null，而不是虚构身份。 */
    @Test
    void returnsNullForNullInput() {
        // Arrange / Act：不经过业务查询，单独验证转换边界。
        CurrentSellerResponse response = SellerConverter.INSTANCE.toCurrentResponse(null);

        // Assert：有效性校验仍是 Query 调用领域规则的责任。
        assertNull(response);
    }

    /** 关联信息缺失时，不从卖家主键猜账号编号。 */
    @Test
    void doesNotInventAccountIdWhenAccountInfoIsMissing() {
        // Arrange：仅测试转换器的 null 安全，不代表允许这种身份通过业务校验。
        Seller seller = sellerWithIdentity();
        seller.setAccountInfo(null);

        // Act：MapStruct 安全读取嵌套字段。
        CurrentSellerResponse response = SellerConverter.INSTANCE.toCurrentResponse(seller);

        // Assert：已有卖家编号原样转换，缺失账号编号保持缺失。
        assertEquals(200L, response.getSellerId());
        assertNull(response.getAccountId());
    }

    /** 卖家主键缺失时，也不能从账号编号回退生成 sellerId。 */
    @Test
    void doesNotFallBackToAccountIdWhenSellerIdIsMissing() {
        // Arrange：领域规则会拒绝这种对象；转换器自身不应悄悄补编号。
        Seller seller = sellerWithIdentity();
        seller.setId(null);

        // Act：身份来源严格按显式映射。
        CurrentSellerResponse response = SellerConverter.INSTANCE.toCurrentResponse(seller);

        // Assert：不使用账号编号，也不从另一个副本静默回退卖家编号。
        assertEquals(10L, response.getAccountId());
        assertNull(response.getSellerId());
    }

    /** 构造带真实关联的卖家，账号编号与卖家编号刻意不同。 */
    private Seller sellerWithIdentity() {
        Seller seller = new Seller();
        seller.setId(200L);
        seller.getSellerInfo().setSellerId(200L);
        seller.getAccountInfo().setAccountId(10L);
        return seller;
    }
}
