package com.xingyun.training.pay.server.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 装配配置：扫描支付域真实的 Mapper 接口并启用数据库分页。
 */
@Configuration
@MapperScan(basePackages = "com.xingyun.training.pay.infrastructure.repository",
        annotationClass = Mapper.class)
public class MybatisPlusConfig {
    /**
     * 只注册带 @Mapper 的持久化接口；同包下的 PO/MapStruct Converter 接口不注册为 Mapper，
     * 避免 Spring 把编译生成的静态转换器误当成 MyBatis 映射器。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件按连接识别 H2/MySQL 方言；页大小上限由仓储显式校验，不由插件静默截断。
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
