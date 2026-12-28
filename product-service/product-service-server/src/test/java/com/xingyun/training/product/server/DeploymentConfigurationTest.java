package com.xingyun.training.product.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 验证部署配置的加载和覆盖顺序，不创建数据源、不连接真实 Nacos/MySQL。
 */
class DeploymentConfigurationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void testLzShouldOverrideLocalDefaultsAndLoadImportedDatabaseSettings() throws Exception {
        Path importedConfig = temporaryDirectory.resolve("product-service.yml");
        Files.writeString(importedConfig, """
                spring:
                  datasource:
                    url: jdbc:mysql://example.invalid:3306/test_product
                    username: product_test
                    password: test-only-password
                app:
                  jwt:
                    secret: test-only-shared-user-secret-key
                """);

        SpringApplication application = new SpringApplication(ConfigurationProbe.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setRegisterShutdownHook(false);
        application.setLogStartupInfo(false);

        // 用本地文件模拟配置中心的导入结果，只检查配置，不启动业务组件。
        try (ConfigurableApplicationContext context = application.run(
                "--spring.profiles.active=test-lz",
                "--PRODUCT_CONFIG_IMPORT=" + importedConfig.toUri(),
                "--spring.cloud.nacos.config.enabled=false",
                "--spring.main.banner-mode=off")) {
            Environment environment = context.getEnvironment();
            assertEquals("test", environment.getProperty("spring.cloud.nacos.discovery.namespace"));
            assertEquals("DEFAULT_GROUP", environment.getProperty("spring.cloud.nacos.discovery.group"));
            assertEquals("true", environment.getProperty("spring.cloud.nacos.discovery.enabled"));
            assertEquals("com.mysql.cj.jdbc.Driver", environment.getProperty("spring.datasource.driver-class-name"));
            assertEquals("jdbc:mysql://example.invalid:3306/test_product", environment.getProperty("spring.datasource.url"));
            assertEquals("product_test", environment.getProperty("spring.datasource.username"));
            assertEquals("never", environment.getProperty("spring.sql.init.mode"));
            assertEquals("false", environment.getProperty("spring.h2.console.enabled"));
            assertEquals("test-only-shared-user-secret-key", environment.getProperty("app.jwt.secret"));
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfigurationProbe {
    }
}
