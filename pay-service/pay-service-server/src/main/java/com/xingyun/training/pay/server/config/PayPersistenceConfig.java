package com.xingyun.training.pay.server.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 交易库的 Mapper 扫描与分页装配。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Configuration(proxyBeanMethods = false)
@MapperScan(basePackageClasses = OrderMapper.class)
public class PayPersistenceConfig {

    /**
     * 注册分页插件，由实际数据源决定 SQL 方言。
     *
     * @return 已启用分页的 MyBatis-Plus 拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        var interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
