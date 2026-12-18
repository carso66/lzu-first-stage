package com.xingyun.training.product.infrastructure.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** Registers the four single-table product mappers. */
@Configuration
@MapperScan("com.xingyun.training.product.infrastructure.db.mapper")
public class MybatisMapperConfig {
}
