package com.xingyun.training.product.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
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
}
