package com.xingyun.training.product.infrastructure.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description MyBatis-Plus 分页插件与 Mapper 扫描配置。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Configuration
@MapperScan("com.xingyun.training.product.infrastructure.db.mapper")
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 拦截器（启用分页插件）。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
