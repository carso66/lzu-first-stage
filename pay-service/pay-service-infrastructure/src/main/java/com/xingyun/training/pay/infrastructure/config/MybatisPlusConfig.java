package com.xingyun.training.pay.infrastructure.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description 注册交易仓储使用的 MyBatis-Plus 分页插件。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Configuration
public class MybatisPlusConfig {

    /** 按当前数据源方言执行分页与总数查询。 */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
