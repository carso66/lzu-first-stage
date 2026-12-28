# 支付代码迁入说明

- 目标分支：`220250946451`，基线提交 `7efa826`。
- 新版 `pay-service/` 来源：`liantiao1` 的 `db928e1`（联调环境基线）。
- 原支付项目保留在 `pay-service2/`，仅修改外层目录，内部文件保持原样。
- `user-service/`、`product-service/` 完全保留目标分支版本。

新版支付的商品适配层使用目标分支已有的客户端包路径、错误码和状态枚举。
目标商品库存请求只有 `quantity`，没有 `deductRequestId`；支付域内部仍保留扣减编号，
但适配层不向商品服务传递该字段，因此不能依赖该编号实现上游库存幂等。
库存写调用仍禁止自动重试。HTTP 契约测试验证实际发送数量及请求字段。

`pay-service2/` 用作旧版留档，Maven 坐标、服务名、端口和数据库仍为原值。
不要同时安装或部署两套支付项目到相同 Maven 仓库及运行环境。旧版构建命令：

```bash
mvn -f pay-service2/pom.xml clean test
```

新版默认使用 `test-lz`，部署前按 `deploy/test-lz/README.md` 准备 MySQL 和 Nacos 配置。
源码目录互相独立；Git 分支切换不会清理 Maven 缓存或切换已运行的进程。
