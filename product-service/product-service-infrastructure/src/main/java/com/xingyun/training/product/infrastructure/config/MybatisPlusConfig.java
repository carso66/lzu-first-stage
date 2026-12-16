package com.xingyun.training.product.infrastructure.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description 商品服务的 MyBatis-Plus Mapper 扫描与分页配置。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Configuration
@MapperScan("com.xingyun.training.product.infrastructure.db.mapper")
public class MybatisPlusConfig {

    /** 注册分页拦截器，使用 MySQL 方言。 */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
