# product-service · 商品域

W2 商品域。发布、上架、下架通过 OpenFeign 查询用户域当前有效卖家。

## 启动

使用 JDK 21，在 IDEA 中分别运行 `UserServiceApplication`、`ProductServiceApplication`。
默认使用各自的 H2 内存库，重启会丢失数据。按需选择以下一种模式：

| 模式 | 用户服务（8081） | 商品服务（8082） |
| --- | --- | --- |
| 本地直连 | `local`，默认关闭发现 | 不启用 `nacos`，设置 `USER_SERVICE_URL=http://127.0.0.1:8081` |
| 本地注册发现 | `local`，设置 `LOCAL_NACOS_DISCOVERY_ENABLED=true` | Active profiles 填 `nacos`，移除固定 URL |

**[Nacos + Feign 联调指南与自动验收](docs/Nacos-Feign本地联调.md)** ·
[用户 Swagger](http://localhost:8081/swagger-ui/index.html) ·
[商品 Swagger](http://localhost:8082/swagger-ui/index.html)

## 范围

- 类目树：新增、修改、树查询；父/层级/排序/状态；防环、同级不重名。
- 属性模板：属性名、可选值、是否 SKU 维度、是否必填。
- 商品：SPU + SKU；类目、属性值、价格（分）、库存。
- 商品详情、列表、上下架。
- 内部接口：按 SKU 查询、扣库存（条件更新）。

## 依赖

- 用户服务：卖家登录、token、卖家信息。
- 数据库：mall_product。
- Nacos：本地 `nacos` profile 仅用于注册发现，不依赖远程配置中心；无网关。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/categories | 新增类目 |
| PUT | /api/categories/{id} | 修改类目 |
| GET | /api/categories/tree | 类目树 |
| POST | /api/attribute-templates | 新增属性模板 |
| GET | /api/attribute-templates | 属性模板列表 |
| POST | /api/products | 发布商品 |
| GET | /api/products/{id} | 商品详情 |
| GET | /api/products/page | 商品分页 |
| PUT | /api/products/{id}/on | 上架 |
| PUT | /api/products/{id}/off | 下架 |
| GET | /internal/skus/{skuId} | 内部 SKU 查询 |
| POST | /internal/skus/{skuId}/deduct | 内部扣库存 |

## 必修

- 类目树、属性模板、商品/SKU、上下架。
- 扣库存条件更新，库存不足返回明确错误。

## 选修

- 类目缓存；属性模板校验扩展；商品列表索引优化；图片/描述字段扩展。

## 文档

- [PRD](docs/PRD.md)
- [当前技术方案与 11 步开发顺序](docs/W2%20商品域技术方案（详细设计）.md#13-当前生效的-11-步开发顺序与评审门禁)
- [纠正前开发顺序的对照分析](docs/商品域开发顺序对照分析.md)
- [正确顺序练习分支指南](docs/商品域正确顺序练习分支指南.md)

## W2 任务

**2026-12-22 纠正后生效；旧“领域规则先实现，再补其他层”的顺序已废止。** 业务调用顺序不等于开发顺序，不能按一个功能直接从 domain 写到 HTTP 后才补定义。

1. 读 PRD、明确范围和测试计划，完成 1–6 定义包：模型/值对象/ErrorCode → client → Cmd/Query 接口 → DomainFacade/静态 DomainService 签名 → Repository/PO/空 Mapper/DDL → UserAbility 接口。
2. 通过 S2 定义与方案评审后才开始实现；未通过不写领域业务规则或其他层业务实现。
3. 按 7 仓储 → 8 跨服务 → 9 领域规则 → 10 应用编排 → 11 Controller 与仅 @Service 的门面实现推进，各层同步测试。
4. 全域需覆盖类目、属性、商品/SKU、上下架及内部 SKU 查询/扣库存；单接口练习不适用项应与导师确认，不冒充全域验收。
5. Swagger、覆盖率、真实环境联调与库存 10 抢 1 按实际证据验收，再由负责人审阅提交/PR；不因文档纠正或已有 12 个接口而追认新练习已完成。
