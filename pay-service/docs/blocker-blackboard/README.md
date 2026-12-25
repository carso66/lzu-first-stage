# 支付域阻塞项 · 多 Agent 黑板讨论（2026-12-23）

## 讨论目标

负责人要求：**再次审查整体代码情况与实现效率（不用太复杂、不用太严谨）**，用多 Agent 黑板模式讨论 D01～D09，最后说明：
1. 哪些问题其实不用负责人拍板、按推荐直接定即可；
2. 对仍需负责人拍板的问题，给出**最简单、最优**的方案及理由。

本轮只讨论与写黑板记录，**不改代码、不改技术方案正文、不 git 提交**。最终由负责人拍板。

## 规则

- 第一轮：每位 Agent 独立阅读本文件、技术方案 §14、相关代码后写 `round1-<角色>.md`，不参考他人。
- 第二轮：阅读其余 Agent 的第一轮发言后写 `round2-<角色>.md`（同意/反对/修正 + 理由）。
- 汇总：`consensus.md` 给出共识、分歧、最终推荐。
- 发言要短（每人每轮 600～1200 字），只谈判断与依据，不复述代码。
- 依据必须来自真实文件/行号或明确标注为工程常识推断。

## 代码事实快照（请自行抽查验证，行号以实际为准）

- 工作区：`C:\Users\如玧\Desktop\lzu-first-stage-study`
- 技术方案：`pay-service\docs\W3 支付域技术方案.md`（v0.2，D01～D09 在 §14，约 914～922 行）
- PRD：`pay-service\docs\PRD.md`（第 108～111 行：跨服务协作与异常补偿原则，允许“退还库存补偿**或**明确告警”；不做分布式事务框架）
- 课程规范：`course\lessons\05-DDD与规范.md:173`（“`@Transactional` **必须加在 `CmdFacadeImpl` 的写编排方法上**”）、`:190`（第 10 步 Cmd/Query 实现 + 单测）、`:37`（本地事务 + 条件更新 + 补偿）
- pay-service 现状（7 模块，骨架）：domain 有 `Order`（buyerId、status、amount、items）、`Payment`（paymentNo、orderNo、amount、status、idempotentKey）、`UserAbility{getBuyer(Long)}`、`ProductAbility{getSku, deductStock}`、`OrderRepository`/`PaymentRepository` 接口；application 只有 `OrderFacadeImpl`/`PaymentFacadeImpl` 空壳、TokenInterceptor、UserContext、GlobalExceptionHandler；无 Cmd/Query 实现、无 DomainService、无 RepositoryImpl。
- 鉴权：pay `JwtTokenService.parse` 以 JWT `sub` 为 `LoginUser.accountId`，另有 `userId` claim；`TokenInterceptor` 校验 Bearer 后写入 UserContext。
- user-service `AccountCmdFacadeImpl.login`：token 的 subject=accountId、`userId`=account.getId()（**与 accountId 相同，不是 buyerId**）；`CurrentSellerQueryTest` 明确“禁止按 userId 猜卖家编号”。
- user-service：`BuyerController` 有 register/detail/page/update/status（detail/page 按 buyerId，不能按 accountId 查）；`InternalSellerController` 有 `GET /internal/sellers/current`（无参，凭 Bearer 实时查当前有效卖家，路径 `/internal/**` 走现有 TokenInterceptor，**无额外服务间身份隔离**）。**没有**“当前买家”或“按 accountId 查买家”的接口。
- product-service：`InternalSkuController` 只有 `GET .../internal/skus/{skuId}` 与 `POST .../internal/skus/{skuId}/deduct`（`ProductApiConstants` 常量）。**没有**回补/恢复库存接口；SKU 扣减无幂等键，重复请求会再扣。
- 现有事务惯例：user-service `BuyerCmdFacadeImpl:49`、`SellerCmdFacadeImpl:48`，product-service `ProductCmdFacadeImpl:64/81/96/110` 等 `@Transactional` 都标在 **CmdFacadeImpl 写方法**上；未发现标在 DomainFacade 的先例。
- 课程 W3 示例（`course\weeks\W3-支付域与交易闭环.md:139-152`）写 `orderDomainFacade.save(order); // 本地 @Transactional`，与 05 的“必须”冲突 → 即 D09。

## 待讨论的九个问题（技术方案 §14 原文摘录）

- **D01 阻塞** 如何得到当前登录买家的 `buyerId`？token 只有 accountId；user-service 没有当前买家/按账号查买家接口。
  - A：user-service 新增内部接口 `GET /internal/buyers/current`（凭 Bearer 返回当前有效 buyer，仿 `/internal/sellers/current`）；pay `UserAbility.currentBuyer()` 调它。需负责人单独批准跨域改 user-service。
  - B：不改 user-service；请求方传 `buyerId`（改对外契约：下单/分页加参数），pay 调 `GET /api/buyers/{buyerId}` 并校验 accountId 一致与启用。
  - C：user-service 新增按 accountId 查买家接口，pay 用 token.accountId 调。
  - D：pay 本地维护 accountId→buyerId 映射（副本，不推荐）。
- **D02** `order_item.product_name` 快照来源（SkuResponse 只有 spec，无 productName）：A 调 getSku + ProductFacade.detail(productId) 取商品名只存 name；B 存 `name + " " + spec`；C 改商品域 SKU 契约加 productName。
- **D03** 归属校验边界（订单详情、支付查询、发起支付、mock-success 四类接口）：A 全部本人，非本人 403；B 读接口不校验、写接口仍必须校验。
- **D04** FAILED 支付状态如何产生：A 不新增 HTTP 接口，仅模型/单测保留 FAILED 规则；B 新增选修 `mock-fail` 接口。
- **D05** 下单 items 同一 skuId 重复出现：A 直接 400 拒绝；B 合并数量。
- **D06** 已存在非 INIT 支付单/订单已 PAID 时再次发起支付的错误码：方案1 订单非 CREATED→5104，否则有非 INIT 支付单→5103；方案2 一律 5103；方案3 一律 5104。
- **D07** 上游失败错误码映射：A 收敛到支付域自己的码并新增 503 `DEPENDENCY_UNAVAILABLE`（买家不存在/禁用→403、SKU 不存在/下架/禁用→400、库存不足→409 5102、上游401→401、其他→503）；B 保留上游语义（404/403）；C 其他。
- **D08 阻塞** 扣库存后落单失败/后续 SKU 失败时库存回补从哪里来（商品域当前没有回补接口）：
  - A：product-service 新增回补接口（如 `POST /internal/skus/{skuId}/restore`，`{quantity}`，需定义幂等/防重复加回/权限/测试）；pay `ProductAbility.restoreStock` 调它；需负责人批准跨域改商品域。
  - B：不新增接口；只打结构化 ERROR 日志（orderNo、skuId、quantity、原因），不自动回补，如实声明库存可能已扣、无法自动恢复，需人工核对（PRD 允许“补偿**或**明确 ERROR 告警”）。
- **D09 阻塞** 下单落单的 `@Transactional` 应标在哪一层：
  - A：按 05 在 `OrderCmdFacadeImpl.create` 标 `@Transactional(rollbackFor = Exception.class)`，远程扣减/回补在事务内，落单异常必须抛出；
  - B：按 W3 示例在 `OrderDomainFacadeImpl.save` 标，Cmd 不标，远程调用在事务外。
  - 仅涉及下单落单；支付创建沿用 `PaymentDomainFacade.save` 独立事务 + Cmd 外层 catch 重查；mock-success 的 `@Transactional` 固定在 `PaymentCmdFacadeImpl.mockSuccess`。

## 负责人希望看到的结果

- 哪些项根本不需要拍板（有明确唯一最优解、风险可接受）→ 直接推荐；
- 哪些项是真正需要负责人选择（涉及跨域改动/契约变更/范围取舍）→ 给出最简单最优方案并说明代价；
- 推荐要偏向“实现简单、代码少、够用”，不要过度设计（用户原话：不用太过复杂，不用太过于严谨）。
