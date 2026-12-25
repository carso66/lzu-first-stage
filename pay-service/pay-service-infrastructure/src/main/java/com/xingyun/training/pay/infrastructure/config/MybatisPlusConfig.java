package com.xingyun.training.pay.infrastructure.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 显式扫描 Pay Mapper，并支持 MySQL 及本地 H2 MySQL 模式分页。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Configuration(proxyBeanMethods = false)
@MapperScan("com.xingyun.training.pay.infrastructure.db.mapper")
public class MybatisPlusConfig {

    /** 注册分页拦截器，不能只定义 Page 参数却遗漏数据库分页插件。 */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
