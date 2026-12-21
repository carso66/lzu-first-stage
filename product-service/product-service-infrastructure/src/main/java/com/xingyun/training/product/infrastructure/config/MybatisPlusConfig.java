package com.xingyun.training.product.infrastructure.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置，指定数据库 Mapper 的扫描位置。
 *
 * @author 令小刚
 * @date 2026-12-16
 */
@Configuration  // 让 Spring 识别配置类
@MapperScan("com.xingyun.training.product.infrastructure.db.mapper")  // 告诉 Mybatis 去哪里寻找 Mapper 接口
public class MybatisPlusConfig {
    /**
     * 启用数据库真实分页和 count 查询；保留超出末页返回空列表的默认行为。
     * 按连接识别 H2/MySQL 方言；1～100的页大小由用例/仓储显式校验，不由插件静默截断。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
