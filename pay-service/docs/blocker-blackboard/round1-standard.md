# 第一轮 · 课程规范派

依据：05 是统一研发与 Code Review 基线、适用答辩验收（05:3-4），落点以 user-service 为准；W3 是本周任务与验收单。

| 编号 | ①选择 | ②理由 | ③需负责人拍板 | ④代价/风险 |
|---|---|---|---|---|
| D01 | A | user-service 已有 `/internal/sellers/current` 同构样板（InternalSellerController:31）；W3:33 要求“保持契约签名不变”，B 改下单/分页入参违反基线；C 多暴露按账号查询面；D 造数据副本。 | **需要**（跨域改 user-service，须单独提交/评审/回归；实时校验角色 BUYER 且账号、买家启用，禁止拿 token.userId 猜 buyerId，见 CurrentSellerQueryTest:51） | 多改一域、多一次 Feign 调用；user-service 要补接口与回归测试。 |
| D02 | A | PRD、W3:24 写的都是“商品名称/商品名”快照；A 调 getSku + ProductFacade.detail(productId) 取 name，符合字面；B 把 spec 拼进 productName 改变语义且可能超 VARCHAR(128)（方案 §13）；C 改商品域契约，不必要。 | 不需要 | 同商品多规格名称相同，靠 skuId 区分；每个 productId 去重只调一次 detail。 |
| D03 | A | 四类接口一律本人、非本人 403；写接口必须校验是底线，读接口放开即水平越权；pay 本地用 order.buyerId 即可判断，不动上游。 | 不需要 | 支付单查询需先查订单再比对 buyerId，多一次本地查询；403/404 不要泄露单号是否存在。 |
| D04 | A | PRD 六个必做接口没有 mock-fail，负责人已确认“选修不做”（方案 §14 末）；W3:191 只要求 FAILED 单 mock-success 返 409，可用测试夹具预置 FAILED，模型/DomainService 保留规则即可。 | 不需要（要做 HTTP 演示再加 mock-fail，属新增选修，需另批） | FAILED 只能单测/夹具覆盖，Showcase 不能经 HTTP 现场演示失败流转。 |
| D05 | A | 规则明确、实现最少，W3 无合并语义要求；B 还要定义合并后数量上限与顺序，徒增分支。 | 不需要 | 客户端重复行收到 400，属可接受约束。 |
| D06 | 方案1 | W3:67-70 的 `assertCanPay` 先判订单非 CREATED 抛 INVALID_STATUS(5104)，W3:157 已 SUCCESS 抛 DUPLICATE_PAY(5103)，方案1 正是课程示例顺序；W3:191 也写 409（5104/5103）皆可。 | 不需要 | FAILED 单再次发起给 5103（订单仍 CREATED），与“一订单一单、FAILED 不可逆”一致，文档需写明。 |
| D07 | A | 05:171 要求各服务定义专属错误码枚举、对外只暴露本域语义；W3:188/189 验收就是买家禁用 403、库存不足 409(5102)；B 透出上游 404/403 会让码表散乱。503 是本域枚举新增、不改签名。 | 不需要 | 需在 ErrorCode 加 503 并同步 GlobalExceptionHandler.toStatus；上游 401 与依赖故障要区分，否则买家会被误判为登录失效。 |
| D08 | B | PRD:111 与 W3:192 都允许“补偿或 ERROR 告警”二选一；A 要改 product-service，回补还需另定幂等/防重复加回/权限（deduct 本身无幂等键，InternalSkuController:69），成本大；B 只动本服务。 | **需要**（跨域改商品域 or 接受人工兜底，属范围取舍） | 库存可能已扣无单，仅 ERROR 日志（orderNo、skuId、quantity、原因），必须如实声明不自动恢复、需人工核对，不宣称强一致。 |
| D09 | A | 05:3 明确为统一研发与答辩验收基线，05:173 用“必须”要求标在 CmdFacadeImpl 写编排；W3:144 只是课堂示例注释。现有 user/product 的 `@Transactional` 全在 CmdFacadeImpl（BuyerCmdFacadeImpl:49、ProductCmdFacadeImpl:64 等），无 DomainFacade 先例；05:4 规定以 user-service 为准。 | 不需要（按 05 直接定；若负责人要按 W3 示例选 B，属对 05 的例外豁免，须明确拍板） | A 把远程扣减/回补包在事务内，事务变长、占用连接（Feign 默认 10s/60s），且远程本就不受本地事务保护；落单异常必须抛出，补偿在 catch 里先做再抛。 |

小结：真正要负责人拍板的只有 **D01**（跨域改 user-service）与 **D08**（跨域改商品域 vs 人工告警）；D09 按 05 的“必须”即可定 A；其余按上表直接定。
