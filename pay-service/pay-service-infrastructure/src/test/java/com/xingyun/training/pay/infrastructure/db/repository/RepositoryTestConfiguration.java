package com.xingyun.training.pay.infrastructure.db.repository;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * <p> @description 仓储层集成测试的独立 Spring 配置，仅扫描 infrastructure 模块。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan("com.xingyun.training.pay.infrastructure")
public class RepositoryTestConfiguration {
}
