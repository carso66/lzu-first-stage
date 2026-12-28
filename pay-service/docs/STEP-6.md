# W3 第6步：外部能力接口与返回对象

本步完成 UserAbility、ProductAbility 与 BuyerInfo、SkuInfo 的契约；HTTP/Feign、Token透传、异常解包实现在第8步。本步没有调用真实 User/Product，也不代表三服务联调已通过。

## 1. Ability 为什么在 domain

领域与应用需要“查买家”“查商品”“扣库存”这些能力，但不应该知道远端IP、Feign、JSON包装或上游Response。因此由 domain 定义接口，infrastructure-port 在第8步实现。只有单一实现需求，当前不额外建立多Provider注册机制。

```mermaid
flowchart LR
    Cmd[Cmd业务编排] --> Ability[domain中的Ability接口]
    Ability -.第8步.-> Impl[infrastructure-port能力实现]
    Impl --> Proxy[Feign Proxy与Token透传]
    Proxy --> Remote[User或Product]
```

Repository 同样是领域接口，但它访问 Pay 自己的数据库；Ability 使用 Pay 以外的能力。静态 DomainService 只判断已拿到的数据，不发HTTP。

## 2. 用户能力

`UserAbility.getBuyer(buyerId)` 保留原签名，返回扩展后的 BuyerInfo：

| 字段 | 来源与语义 |
|---|---|
| buyerId | BuyerResponse.buyerId，不能用accountId代替 |
| accountId | 档案关联账号及账号详情的编号，适配层核实一致 |
| name、status | 买家档案姓名和实时状态 |
| accountStatus、accountRole | AccountResponse.status、role，不能只信Token声明 |

买家详情本身不包含账号状态，第8步必须再调用真实账号详情接口。已有但禁用的状态如实返回，由第9步纯规则核对双方启用、BUYER角色及登录编号匹配。缺失或明确权限拒绝映射403；超时及异常响应映射500，不能把服务故障说成买家禁用。

## 3. 商品能力

```java
SkuInfo getSku(Long skuId);
boolean deductStock(Long skuId, int quantity, String deductRequestId);
boolean restoreStock(Long skuId, int quantity, String deductRequestId);
```

旧二参数扣减没有调用者或实现，现已由带编号签名替代，没有通过default方法偷偷回退到无编号扣减。Product仍保留旧HTTP格式兼容其他调用方，但Pay新订单统一使用带编号协议。现有七条Pay HTTP契约没有改变。

查询先读 `/internal/skus/{skuId}`，再按productId读商品详情。SkuInfo.productName来自商品name；price为Long分价；status归一为“商品ON且SKU启用时1，否则0”。库存为0不改变此状态，但买足数量仍会被后续库存预检拦截。预检不替代原子扣减。

扣减及回补均发送 quantity、deductRequestId。编号只含字母、数字、下划线、连字符，长1～128；同次操作重放原编号、原SKU、原数量和原买家身份。回补只支持原整笔数量。

| 结果 | Pay契约 |
|---|---|
| HTTP成功、code=0、data=true | 明确成功，返回true |
| Product 4202 | 扣减条件不满足，映射5102 |
| SKU或商品缺失 | 404资源缺失 |
| 编号冲突4204 | 保留冲突语义，不换新编号重新扣；不得误报为单纯库存不足 |
| 回补4203/4204/4205 | 保留上游码和上下文供补偿核实，不能误报成功 |
| 超时、响应丢失、500或结构异常 | 异常保留结果未知语义，不能降级成false或盲目重试 |

boolean仅在明确成功时返回true；明确业务拒绝或未知结果均用异常交给编排处理。第8步的适配异常应保留原因及上游业务码，第10步区分成功、明确失败与未知项，持续使用原编号核实和补偿。

## 4. 边界与回顾

Product要求有效买家Token，尚无独立Pay服务身份，不能宣称库存接口只能被Pay调用。Token在第8步由原请求透传一次，不添加重复Bearer、不写日志。

本步仅在Pay内修改接口、信息对象及相关规则注释，不更改上游服务。阅读时先比较Ability和Repository，再对照实际BuyerResponse/AccountResponse，解释为什么新增accountStatus、为什么扣减必须有编号、为什么超时不能当成库存不足。

2026-12-25 执行 `mvn -f pay-service/pom.xml clean test`：父工程及七个模块BUILD SUCCESS，65项测试通过，失败0、错误0、跳过0，差异格式检查通过。本阶段不编写仅验证字段getter/setter的测试，也不把接口定义当成真实远程实现。
