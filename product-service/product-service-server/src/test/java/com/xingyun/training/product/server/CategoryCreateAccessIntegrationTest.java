package com.xingyun.training.product.server;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 使用真实 Token、拦截器、应用服务和 H2，验证类目创建权限的完整 HTTP 链路。
 * MockMvc 不占用 8082 端口；测试事务仅用于数据隔离，不作为业务事务回滚证据。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:category_create_access_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class CategoryCreateAccessIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 显式清理上下文，HTTP 测试必须从请求头恢复身份，不能依赖上个测试。 */
    @BeforeEach
    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 没带 Token 时返回 401，数据库记录数保持不变。 */
    @Test
    void rejectsRequestWithoutTokenAndDoesNotInsert() throws Exception {
        // Arrange：请求本身合法，只缺少认证信息。
        long before = categoryCount();

        // Act + Assert：走真实拦截器，既检查 HTTP 也检查业务码和数据库状态。
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"未登录类目"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, categoryCount());
        assertNull(UserContext.get());
    }

    /** 有效的买家 Token 可以完成认证，但创建类目仍返回 403，且不新增记录。 */
    @Test
    void rejectsBuyerTokenAndDoesNotInsert() throws Exception {
        // Arrange：通过项目现有服务签发真实测试 Token，不 Mock 登录或鉴权组件。
        String token = tokenFor("BUYER");
        long before = categoryCount();

        // Act + Assert：买家请求在 Cmd 权限检查处失败。
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"买家不应创建的类目"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, categoryCount());
        assertNull(UserContext.get());
    }

    /** 卖家正常创建，响应默认值正确且真实数据库只增加一条记录。 */
    @Test
    void allowsSellerTokenAndPersistsCategory() throws Exception {
        // Arrange：保持未传父编号、排序和状态的原有新增约定。
        String token = tokenFor("SELLER");
        long before = categoryCount();

        // Act + Assert：验证完整 VO 转换及规范化后的业务结果。
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" 卖家权限测试类目 "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("卖家权限测试类目"))
                .andExpect(jsonPath("$.data.parentId").value(0))
                .andExpect(jsonPath("$.data.level").value(1))
                .andExpect(jsonPath("$.data.sort").value(0))
                .andExpect(jsonPath("$.data.status").value(1));
        assertEquals(before + 1, categoryCount());
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM category WHERE name = ? AND parent_id = 0 AND level = 1 AND status = 1",
                Long.class, "卖家权限测试类目"));
        assertNull(UserContext.get());
    }

    /** 买家读取类目树仍然允许，不把写权限限制扩展成未经确认的读权限限制。 */
    @Test
    void allowsBuyerToReadTree() throws Exception {
        // Arrange：使用与写入拒绝测试相同类型的买家登录态。
        String token = tokenFor("BUYER");

        // Act + Assert：只读接口不调用卖家写权限检查。
        mockMvc.perform(get("/api/categories/tree")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isArray());
        assertNull(UserContext.get());
    }

    /** 登录契约的两个编号沿用账号编号，不在本测试里假设它们等于卖家档案编号。 */
    private String tokenFor(String role) {
        return tokenService.issue(new LoginUser(101L, 101L, role, "权限测试用户"));
    }

    /** 查询真实记录数，验证被拒请求不会落库。 */
    private long categoryCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM category", Long.class);
    }
}
