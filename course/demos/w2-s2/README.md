# W2-S2 商品域作业演示 · 执行手册（单一事实源）

> **这是什么**：2026-12-16（周三 S2）课堂演示「如何按 DDD 11 步顺序做完 W2 作业」的执行手册。
> **为什么存在**：对话上下文会被压缩/换模型/新开会话，而本次演示必须跨会话稳定推进，所以把顺序、决策、进度、验收全部落到这一个文件里。
> **唯一权威**：本文件 > 任何聊天记录。文档与聊天冲突时，以本文件为准，并在「决策登记」追加一条说明。
> **维护规则**：只增不删（废弃内容用 ~~删除线~~ 标注）；每完成一步，必须同步更新第 1 节进度看板与第 5 节决策登记。
**提交纪律**：一步一个 commit，格式 `type(scope): 第 N 步 ...`；**每个 commit 必须独立可编译**（用 `git worktree add` 逐个验证过），便于 `git checkout` 讲课时回放任意一步。
> **最后更新**：2026-12-16

---

## 0. 接力提示词（新会话 / 换模型 / 压缩后先贴这段）

```text
请先完整阅读 course/demos/w2-s2/README.md（这是本次演示的唯一事实源），然后：
1) 复述第 1 节「进度看板」里的下一步是哪一步、它的 DoD 是什么；
2) 严格只执行该步，遵守第 9 节「AI 协作协议」，不跳步、不顺手实现下一步；
3) 完成后更新进度看板与决策登记，并按四段式汇报：【第 N 步】改动清单 → 决策/假设 → 验收命令真实输出 → 下一轮所需输入。
```

---

## 1. 进度看板（唯一权威进度，每步完成后更新）

| 编号 | 内容 | 状态 | 产出 / 验收 | commit |
|---|---|---|---|---|
| 0 | 环境与基线核实（JDK21、Maven、离线编译） | ✅ 已完成 | `BUILD SUCCESS`（8 模块） | — |
| 0.5 | **技术方案**（`product-service/docs/TECH.md`：14 节 + 4 张时序图，含属性↔类目建模结论） | ✅ 已完成 2026-12-15 | 方案内审已修正属性关系（D12） | `d4abe53` |
| 1 | 领域模型与错误码（含 Price/Stock 值对象、枚举、ServiceErrorCode；已吸收 D10–D13 四项讲师纠偏） | ✅ 已完成 2026-12-15 | `compile` SUCCESS；域测试 15/15 绿 | `75c3e65` |
| 2 | client 对外契约冻结 | ✅ 已完成 2026-12-15 | 14 个 @PostMapping；11 Request / 5 Response；测试 16/16 绿 | `51d331d` |
| 3 | 应用编排接口（Cmd/Query） | ✅ 已完成 2026-12-15 | 6 个接口（3 Cmd + 3 Query），签名按 D21 用 Request/Response | `28f4412` |
| 4 | 领域门面与领域服务签名 | ✅ 已完成 2026-12-15 | 3 个 DomainFacade + 3 个静态 DomainService（方法体留第 9 步） | `8fe130b` |
| 5 | 仓储契约与数据表（含唯一索引） | ✅ 已完成 2026-12-15 | 4 个 Repository、5 PO、5 空 Mapper、schema 5 表 4 唯一索引 | `17d4cc8` |
| 6 | 跨服务能力接口 UserAbility | ✅ 已完成 2026-12-15 | `UserAbility` + `SellerInfo`，domain 零 Feign 零 HTTP | `65ccb10` |
| G1 | 契约评审门禁（S2 评审点） | ✅ 已通过 2026-12-15 | 8 条核对全部为 0 违规，14 接口冻结，21 个错误码 | 见 8.2 记录 |
| 7 | 仓储实现 + Converter + 单测 | ✅ 已完成 2026-12-16 | 5 个 Converter + 4 个 RepositoryImpl；新增 32 个单测 | `c3faf1e` |
| 8 | Feign 能力实现 + Token 透传 + 单测 | ✅ 已完成 2026-12-16 | 打包 install 成功；12 个 port 单测；依赖边界结构验证通过 | `042beef` |
| G2 | 联调门禁（打包 / Nacos / 401·403·503） | ✅ 已通过 2026-12-16 | 18 条用例实测：200×7 / 4004 / 401×2 / 4202 / 4201 / 4301 / 503；发现并修复 500→503 | 见 8.5 |
| 9 | 领域门面/服务实现 + 单测 | ✅ 已完成 2026-12-16 | 3 个 DomainFacadeImpl + 3 个规则体；新增 67 个单测；全量 134 绿 | `a7e6637` |
| 10 | Cmd/Query 实现 + Mockito 单测 | ✅ 已完成 2026-12-16 | 6 个 FacadeImpl + 7 个转换器；新增 28 个单测；全量 162 绿 | `378b2f1` |
| 11 | Controller / FacadeImpl 收口 + 并发 test | ✅ 已完成 2026-12-16 | 3 Controller / 18 VO / 3 VOConverter；14 条路径与契约 0 差异；10 线程并发 1 成功 9×4202；全量 194 绿 | `b7417dc` |
| G3 | 交付门禁（全量测试 + 两张图 + PR） | ◐ 已完成（PR 按指示未提交）2026-12-16 | `clean test` 194 绿 + 并发测试 + 两张图；PR 待指令 | `b7fdcbb` / 见 8.5 |

**下一步：推分支 + 建 PR（等你确认后再执行）**。第 1–11 步、G1–G3 已完成；G3 的 PR 一项按指示跳过。

---

## 2. 基线事实（已核实，勿重复调研）

| 事实 | 证据 / 值 |
|---|---|
| 演示日期 | 2026-12-16（周三 S2，90 min） |
| 课程定位 | W2 S2：技术方案 + 1–6 步评审 / Nacos+Feign Token 透传 / 并发防超卖 / 用例评审 |
| 当前分支 | `feat/product_demo`（比本地 main 领先 26 个提交，user-service 为完整样板） |
| 工作区状态 | 有未提交改动：`application-*.yml` 已删、`bootstrap-*.yml` 未跟踪、`product-service-server/pom.xml` 已改、`course/demos/` 未跟踪。**开演示分支前先提交这批 bootstrap 改造** |
| JDK | 系统默认 **17**（不可用）；JDK21 在 `/opt/homebrew/opt/openjdk@21` |
| Maven | 系统默认 `mvn` 是 **3.3.9（2015）不可用**；用 `/opt/homebrew/bin/mvn`（3.10.2） |
| 本地仓库 | `/Users/carso/documents/carso/mvnRepo`（约 12G，关键依赖已在，可离线编译） |
| 离线编译基线 | `JAVA_HOME=...openjdk@21 /opt/homebrew/bin/mvn -o -B -f product-service/pom.xml -DskipTests compile` → BUILD SUCCESS |
| `user-service-client` 是否已安装 | **是（2026-12-16）**。`mvn -pl user-service-client -am install` 成功，本地仓库已有 `user-service-client-1.0.0-SNAPSHOT.jar`（此前只有 12/2 的失败记录） |
| 本机 Nacos / H2 | 当前均未运行；`bash tools/local-infra.sh start` 可拉起（Nacos 2.5.5 + H2 TCP 9092） |
| `test-lz` 环境 | `bootstrap-test-lz.yml` 的 `server-addr` 是 **k8s 集群内域名** `nacos.lanzhou-test-mid.svc.cluster.local:8848`（namespace `test`，group `DEFAULT_GROUP`）→ 课堂笔记本**连不上** |
| 端口 | user 8081 / product 8082 / pay 8083 |
| `schema.sql` 缺陷 | `category`、`attribute_template` **没有唯一索引**，同级重名只能靠 Java 判重（需在第 5 步补） |
| product 骨架现状 | `ProductFacadeImpl` 上是 `@RestController` + 全量 `UnsupportedOperationException`；无 MyBatis-Plus / MapStruct；`infrastructure-port` 为空 |

---

## 3. 权威开发顺序（以 course/lessons/05-DDD与规范.md §五.3 为准）

> PPT 的「五组分组图」只是同一套内容的分组视⻆，分组本身没错；**每一步的内容与边界只认文档**。

| 步 | 名称 | 落点模块 | 本步只允许产出 | 禁止 |
|---|---|---|---|---|
| ① | 领域模型与错误码 | `common` + `domain` | 聚合根/实体/值对象、`*Enum`、`ProductServiceErrorCode`、公共 DTO/常量 | 写实现、碰表 |
| ② | client 对外契约 | `client` | `*Facade` + `Request`/`Response` | 依赖 domain/application |
| ③ | 应用编排接口 | `application` | `*CmdFacade` / `*QueryFacade` 接口 | 写 Impl |
| ④ | 领域门面与领域服务定义 | `application` + `domain` | `*DomainFacade` 接口、静态 `*DomainService` **方法签名** | 写规则体 |
| ⑤ | 仓储契约与数据表 | `domain` + `infrastructure` + `server` | `*Repository`、`*PO`、空接口 `*Mapper`、`schema.sql` 建表与**唯一索引** | 写 SQL 实现 |
| ⑥ | 跨服务能力接口 | `domain/ability` | `UserAbility` | 写 Feign |
| G1 | **评审门禁** | — | 1–6 契约冻结，S2 评审通过 | 未过评审不得进 ⑦ |
| ⑦ | 仓储实现 + 单测 | `infrastructure` | 静态 `INSTANCE` 的 `*POConverter`、`*RepositoryImpl`（`Consumer` 局部更新 + 条件更新） | 跨表 JOIN |
| ⑧ | 能力实现 + 单测 | `infrastructure-port` | `UserAbilityImpl` + `UserProxy` + `RequestInterceptor` + Mockito | 业务层裸调 Feign |
| G2 | **联调门禁** | — | client 打包 → 仅 port 层引用 → 双服务 Nacos → 401/403/503 | — |
| ⑨ | 领域门面/服务实现 + 单测 | `application` + `domain` | `*DomainFacadeImpl`（enrich + 判空）、`*DomainService` 规则体 | 跨聚合编排 |
| ⑩ | Cmd/Query 实现 + 单测 | `application` | `*CmdFacadeImpl`（`@Transactional`）、`*QueryFacadeImpl`、`never()` 验证 | 同层互调 |
| ⑪ | Controller / FacadeImpl 收口 | `application` | 拆 `*Controller`、`*FacadeImpl` 只留 `@Service`、Converter 100% 单测、10 线程并发 test | `@RestController` 留在 FacadeImpl |
| G3 | **交付门禁** | — | `mvn clean test` 全绿 + 并发 test + 流程图/时序图 + PR | — |

### 每步的伴生红线（对照文档章节，写代码时直接引用条款）

| 章节 | 红线 |
|---|---|
| §二 | 依赖外向内；`domain` 零 Spring/MyBatis/Web；`client` 只依赖 `common`；**同层禁互调**（Cmd 不调 Cmd、DomainFacade 不调 DomainFacade） |
| §三 | `VO / Request / Response / DTO / Domain / PO` 严禁跨层混用；MapStruct 必须静态 `INSTANCE`，**禁** `componentModel=spring`、**禁** `expression=java(...)` |
| §四 | 贫血聚合 + 静态 `DomainService`；`Mapper` 空接口不联表；修改走 `Consumer` 局部更新，**禁**整对象 `updateById` 覆盖 |
| §五.1 | 金额 `Long` 分、时间 `Long` 毫秒；消灭魔法值；禁全限定类名；Javadoc 必填 |
| §五.2 | `BizException` **只接枚举**；`@Transactional` 只加在 `CmdFacadeImpl` 写方法；`TokenInterceptor` 必须 `afterCompletion` 清理 ThreadLocal |
| §六.1 | 四层单测 + AAA；断言业务字段/`ErrorCode`；**禁**只断言 200；Converter 100% 覆盖 |

---

## 4. 范围裁定（默认执行，可否决）

1. **1–6 步一次冻结全量 12 个接口**，不按聚合分两次定契约（分两次必返工，这正是「设计先行」的演示点）。
2. **7–11 步按「层」推进**（一层覆盖 3 个聚合），不按聚合并行，避免一次生成 20 个文件导致学生无法审阅。
3. **明确不做 / 延后**（课上要讲清，防止 AI 自行加戏）：品牌、营销价、多仓库存、Seata、Redis 分布式锁；~~`domain/service/TokenService` → `domain/ability` 对齐~~ **列为选修整改**，W2 必修不动（会牵动 `TokenInterceptor`）。
4. **提交节奏**：一步一个 commit，格式 `feat(product): step N <动作>`；周五按 git 历史验收开发顺序。
5. **接口清单（12 个）**：`/api/categories` 增/改/树、`/api/attribute-templates` 增/列、`/api/products` 发布/详情/分页/上架/下架、`/internal/skus/{id}` 查、`/internal/skus/{id}/deduct` 扣。

---

## 5. 决策登记（后续每个新决策必须追加一行）

| 编号 | 决策 | 默认结论 | 依据 | 状态 |
|---|---|---|---|---|
| D1 | domain 包结构是否全量迁到 `aggregate/<聚合>/{root,entity,valueobject,repository}` | 迁，与 user-service 100% 对齐，`domain/model/*` 不保留 | §二.1 标准包落点 | 待老师确认 |
| D2 | 错误码是否合并为单一 `ProductServiceErrorCode` | 合并，删除 `common/api/ErrorCode`；`BizException` 删掉 `int` 构造 | §五.2 | 待老师确认 |
| D3 | `ApiResponse`/`PageResult` 何时迁到 `common/domain/{response,dto}` | 第 1 步就迁（此时契约未冻结，改动最便宜），同步改 client 的 import | §二.1 | 待老师确认 |
| D4 | 扣库存/内部 SKU 查询挂在哪个 Facade | 属 Product 聚合内实体，挂 `ProductCmdFacade.deductStock` 与 `ProductQueryFacade.skuDetail`，不新开 Sku CmdFacade | §二 同层禁互调 | 已定 |
| D5 | `sku` 表是否加 `UNIQUE(product_id, spec)` | 加，防重复规格；`CREATE UNIQUE INDEX` 写法兼容 H2/MySQL | §四.3 | 已定 |
| D6 | `UserAbility` 返回类型 | 返回领域值对象 `SellerInfo(sellerId, accountId, status)`，不存在/禁用内部抛 `SELLER_UNAVAILABLE`；不用裸 boolean | §三.2 | 已定 |
| D7 | `UserAbility` 是否加 `*Provider` | 单实现不加 Provider，`UserAbilityImpl` 直接实现接口；将来多实现再引 `AbilityProviderAware` | §四.2 | 已定（可复议） |
| D8 | `ProductFacade.page` 的 `status` 参数类型 | 保持 `String`（契约稳定），内部用 `ProductStatusEnum.from()` 解析，非法抛 `STATUS_INVALID` | §三.2 | 已定 |
| D9 | 枚举 `from()` 对 null/空白 的处理 | 返回 `null` 表示「未传」（不参与过滤）；**非空非法值必须抛** `STATUS_INVALID`/`PRODUCT_STATUS_INVALID`，严禁静默 fallback | §五.1 + 可选查询参数语义 | 已定（第 1 步执行中新增） |
| D10 | 是否定义细粒度接口路径常量 | **不定义**。路径只在 `client` 的 `*Facade` 注解里写一次（Controller 实现该接口天然继承），禁止为每个 URL 建常量类 | 讲师纠偏（原 `ProductApiConstants` 已删除） | 已定 |
| D11 | 枚举是否携带 code + message；对象引用枚举还是 code | 枚举**必须**带 `code` + `message`；**领域对象只持有 code**（`Product.status: String`、`Category/Sku.status: Integer`），跨层与落库都用 code | 讲师纠偏；**有意偏离** user-service 样板（其 `SellerInfo.status` 用枚举类型） | 已定 |
| D12 | 属性与类目的关系 | **多对多**，且关系实体**归属类目聚合**：`Category` 聚合内 `List<CategoryAttribute>`（只存 `attributeId` + `required` + `sort`，不持有属性聚合根）；`AttributeTemplate` 为独立属性池，**删除 `bindings`、不反向持有类目**；反查走 `CategoryAttributeRepository.findByAttributeId`，不进模型；读取时 `enrich` 批量回填 | 讲师纠偏 + 技术方案 §4.2 | 已定 |
| D13 | 属性聚合是否改名 `Attribute` | 暂保留 `AttributeTemplate`（与 PRD 术语、`/api/attribute-templates` 路径一致），语义已确认为「属性池」，**不再持有 bindings** | 术语一致性 | 待复议 |
| ~~D14~~ | ~~解绑类目属性「关系不存在」错误码~~ | **作废**：解绑改为 update 全量覆盖（D18），不存在“解绑一个没挂过的属性”这个场景，`4006` 一并删除 | 二轮评审 | 已作废 |
| D16 | 接口方法风格 | **全部接口统一 `POST + JSON body`**：不用 GET、也不用 PUT；`ProductFacade` 中不得出现 `@GetMapping`/`@PutMapping` | 讲师纠偏（两轮） | 已定 |
| D19 | 路径变量是否保留 | 不保留。路径动词化（`create/update/tree/detail/page/list/save/on/off/deduct`），`id`/`skuId` 一律进 body，Controller/Facade 不出现 `@PathVariable` | 讲师纠偏（三轮） | 已定 |
| D17 | Controller 数量 | **3 个**：`CategoryController` / `AttributeTemplateController` / `ProductController`；SKU 属商品聚合内实体，内部契约**并入** `ProductController`，不设 `InternalSkuController` | 讲师纠偏 | 已定 |
| D18 | 类目属性解绑方式 | 不提供 DELETE 接口：`POST /api/categories/attributes/save` **全量覆盖**（请求体即最终集合，差集即解绑），一次调用同时支持批量绑定与批量解绑 | 讲师纠偏 | 已定 |
| D15 | 第 1 步代码与 D12 的差异 | ① 删除 `AttributeTemplate.bindings`；② `CategoryAttribute` 迁到 `category/entity/`；③ `Category` 增加 `List<CategoryAttribute> attributes`；④ `AttributeTemplateRepository.listByCategoryId` → `findByIds(Collection<Long>)` | 技术方案 §4.2 | ✅ 已执行 2026-12-15 |
| D20 | 类目-属性关系是否单开仓储 | **不单开** `CategoryAttributeRepository`。§四.3「按聚合建仓储、出入参均为聚合根」，关系表的读写由 `CategoryRepository` 承担（实现里注入 `CategoryMapper` + `CategoryAttributeMapper` 两个空接口 Mapper） | 规范 §四.3 优先于 D15 ④ 的早期说法 | 已定 |
| D21 | Cmd/Query 门面签名用 Request/Response 还是 Domain | 按样板与规范 §三.2「Client / Facade / Cmd & Query 对外签名」：**Cmd/Query 直接用 client 的 Request / Response**；只有 DomainFacade 及其以下用 Domain。Request→Domain 的转换在 `*CmdFacadeImpl` 内用 `*RequestConverter` 完成 | 样板 `SellerCmdFacade` + 规范 §三.2 | 已定（修正 7.3 旧说法） |
| D22 | `SellerInfo` 放在哪 | **商品聚合的值对象**：`domain/aggregate/product/valueobject/SellerInfo.java`，`UserAbility` 引用它；不在 ability 包里临时定义 | 讲师纠偏 | 已定 |
| D23 | 索引怎么定 | **按各 Repository 的实际查询条件逐条反推**，只保留有查询支撑的索引；唯一索引左前缀可承担等值查询，不再重复建；删除 3 个冗余/无支撑索引（`idx_category_parent`、`idx_sku_product`、`idx_category_attribute_attr`），最终 5 个非主键索引 | 讲师纠偏 + TECH §5.6 | 已定 |
| D24 | 条件更新怎么写 | **禁止 `setSql` 手写 SQL 片段**，统一用 `LambdaUpdateWrapper#setDecrBy / set` 表达式，列名由方法引用解析 | 讲师纠偏（未知风险高） | 已定 |
| D26 | Feign 适配层职责划分 | `UserProxy` 只做「调用外部契约 + 响应归一 + 翻译成 SellerInfo」，`UserAbilityImpl` 只做「启用状态业务判定」；Token 透传由 `FeignAuthInterceptor` 统一处理，业务代码不碰 Header | 规范 §四.2 + §三.1 | 已定 |
| D27 | 依赖边界怎么验证 | 离线环境 **不用 `dependency:tree`**（插件未缓存会失败，`grep -c` 会静默返回 0 造成假绿）；改用「pom 声明数 + 源码包名引用数 + port 编译通过」三件套 | 本次踩坑 | 已定 |
| D25 | 聚合子集合怎么加载 + 怎么装配 | **不把子集合查询抽象成独立方法**：`findById(id, withAttributes)` / `findAll(withAttributes)` 开关控制；**装配放在转换器**（`CategoryPOConverter.toDomain(po, relations)` / `toDomainList(pos, relations)`，先按 categoryId 分组一次），仓储只查不装；未加载时 `attributes` 必须是非 null 空集合（`@AfterMapping` 兜底）；`findAttributes` 已删除，写操作保留 `saveAttributes` / `removeAttributes` | 讲师纠偏 | 已定 |
| D28 | 「属性不存在」用什么错误码 | 用通用 `NOT_FOUND(404)`，**不新增 4006**（D14 已把 4006 删除，第 6 节全表也没有属性专属「不存在」码） | 第 9 步实现 `AttributeTemplateDomainFacade.getById` 时发现 | 已定 |
| D29 | 改父级是否级联重算子树 `level` | **不级联**：本步只重算被修改节点自身的 `level`；子树层级刷新不在本期接口需求内，留待后续迭代（如需级联，放在第 10 步 CmdFacade 编排或单独迁移脚本） | 第 9 步范围控制 | 已定（可复议） |
| D30 | 扣库存 `quantity <= 0` 的错误码 | `STOCK_INVALID(4403)`（null 同码），与 `Stock.deduct(int)` 的入参校验保持同一语义，不另造 400 | 值对象既有语义 + §五.1 | 已定 |
| D31 | 覆盖保存请求里出现重复 `attributeId` | 直接 `PARAM_ERROR(400)` 拒绝，**不去重、不静默取第一个**：否则会撞 `uk_category_attribute` 唯一索引变成 409，错误语义不可控 | §四.3 唯一索引兜底策略 | 已定 |
| D32 | 第 4 步冻结的 DomainService 签名与 7.4 早期表述不一致 | 以代码为准：`checkSiblingName(boolean)` / `checkParent(Category)` / `checkNameUnique(boolean)` / `fillDefaults(template)`；**「是否存在」由门面查好再传布尔**，领域服务不注入 Repository，只保留规则判定 | §四.1 无状态静态方法 | 已定（文档已对齐） |
| D33 | 第 9 步门面的跨聚合 `enrich` 落在哪 | 本步 3 个门面签名没有「跨聚合只读字段」，`CategoryAttributeResponse` 的 `attributeName/options` 回填后移到第 10 步 `CategoryQueryFacadeImpl`（用 `AttributeTemplateDomainFacade.findByIds` 一次 IN）；DomainFacade **不**做跨聚合拼装 | §三.2 + 7.9 | 已定 |
| D34 | 转换器在第 10 步就落地是否越步 | **不越步**：D21 要求 Request→Domain 在 `*CmdFacadeImpl` 内完成，故本步新建 `*RequestConverter` / `*Converter` 共 7 个，`application` 补 `mapstruct` 依赖；`*VOConverter` 与「Converter 100% 单测」仍按 7.11 留到第 11 步 | D21 + 7.11 分工 | 已定 |
| D35 | 发布商品时 `sellerId` 从哪来 | 取自 `UserContext.get().getUserId()`（Token 解析后写入 ThreadLocal 的 `LoginUser`），**不在请求体里加 sellerId**（契约已冻结）；上下文缺失按 `UNAUTHORIZED(401)` 拒绝 | 契约冻结 + `UserAbility` Javadoc | 已定 |
| D36 | 覆盖保存属性时「属性不存在」怎么判 | 用 `findByIds(请求 id)` 的返回数量 < 去重后的请求 id 数量 → 404（TECH §6.2），错误码沿用通用 `NOT_FOUND`（与 D28 一致），不新增属性专属码 | TECH §6.2 + D28 | 已定 |
| D37 | MapStruct 的 `unmappedTarget` 警告怎么处理 | **保留为警告**，不设 `ReportingPolicy.IGNORE`：`id/createdAt/updatedAt/version` 由仓储回填、`level/attributes` 由领域门面补，忽略策略会掩盖真正的漏映射 | 教学点：编译能过 ≠ 字段映射对 | 已定 |
| D38 | 「卖家禁用时不落库」断言对象换成谁 | 按第 10 步分层改写为 `verify(productDomainFacade, never()).create(any())`，并追加 `verifyNoInteractions(categoryDomainFacade)` 证明卖家校验先于类目查询；7.10 原写的 `productRepository` 是第 7 步的分层口径 | 分层变化 + TECH §6.3 时序 | 已定（已同步 7.10 记录） |
| D39 | 转换器三分工的命名 | 对齐规范 §三.2：`*RequestConverter` = **RequestVO → Request**、`*VOConverter` = **Response → ResponseVO**、`*Converter` = **Request → Domain + Domain → Response**。第 10 步放在 `*RequestConverter` 里的 Request→Domain 迁移到 `*Converter`（否则与规范的 `*RequestConverter` 语义撞名）；~~D21「用 *RequestConverter 完成 Request→Domain」一句作废~~ | 规范 §三.2 + 样板 `SellerRequestConverter`/`SellerVOConverter` | 已定（已改代码） |
| D40 | 并发测试怎么打 | 直接调 `ProductCmdFacade.deductStock`（端到端含 `@Transactional`），**不 Mock 数据库**；断言用 `AtomicInteger` 统计成功/失败 + 失败码集合全为 4202 + 库内 `stock=0`；H2 用 `@SpringBootTest(properties=...)` 把 `LOCK_TIMEOUT` 提到 10s，避免锁等待被误判成 500 | 7.11 + 9.4 R7 prompt | 已定 |
| D41 | Controller 注入什么 | 注入 client 的 `ProductFacade`（运行时唯一实现是 `ProductFacadeImpl`，只有 `@Service`），与 user-service 样板一致；`ProductFacade` 上的 `@FeignClient` 不会被本服务扫描（`@EnableFeignClients` 只扫 user client 包），不存在双 Bean 冲突 | 样板 + 第 8 步 Feign 扫描配置 | 已定 |
| D42 | 第 11 步不引入 springdoc 注解 | Controller 暂不加 `@Tag`/`@Operation`：`product-service-application` 未依赖 springdoc，Swagger 文案留到选修；不影响 14 条路径与契约一致性（已用脚本比对：契约 14 条、控制器展开 14 条、`diff` 0 行） | 依赖最小化 | 已定（可复议） |
| D43 | 下游不可用返回什么 | 新增通用码 `SERVICE_UNAVAILABLE(503)`，`GlobalExceptionHandler` 捕获 `feign.FeignException`（`RetryableException` 与「Load balancer does not contain an instance」都属它）统一转 **503**；错误码 21 → 22，属新增，不改已冻结的 14 接口签名 | G2 联调实测：原被兜底成 500 | 已定（已修复 `b7fdcbb`） |
| D44 | G2 联调的隐含前提 | user-service 的 token 里 `userId == accountId`（样板如此），product 用 `userId` 当 `sellerId` 调 `verifySellerEnabled`；因此联调必须**空库首注册**保证 `accountId == sellerId == 1`。多卖家场景需补「按 accountId 查 seller」能力，列 W3 前选修 | 联调时发现 | 已定（记录风险） |
| D45 | G3 的 PR 本轮到哪 | **PR 本轮不提交**（讲师要求），其余门禁已完成：`clean test` 194 绿、并发测试、两张图；分支 `feat/product_demo` 上 11 个 step commit 可直接回放，PR 描述素材见 8.5 | 讲师指示 | 已定 |

---

## 6. 错误码全表（`ProductServiceErrorCode`）

| 段 | 码 | 常量名 | HTTP | 说明 |
|---|---|---|---|---|
| 通用 | 0 | `SUCCESS` | 200 | |
| 通用 | 400 | `PARAM_ERROR` | 400 | 参数校验失败 |
| 通用 | 401 | `UNAUTHORIZED` | 401 | 未登录/Token 失效 |
| 通用 | 403 | `FORBIDDEN` | 403 | 无权限 |
| 通用 | 404 | `NOT_FOUND` | 404 | 资源不存在 |
| 通用 | 409 | `CONFLICT` | 409 | 唯一索引冲突兜底 |
| 通用 | 500 | `INTERNAL_ERROR` | 500 | 系统异常 |
| 通用 | 503 | `SERVICE_UNAVAILABLE` | 503 | **新增**：下游服务不可用（Feign 连接失败 / 无可用实例），禁止吞成 500 |
| 类目 | 4001 | `CATEGORY_NOT_FOUND` | 404 | 类目不存在 |
| 类目 | 4002 | `CATEGORY_NAME_EXISTS` | 409 | 同级类目重名 |
| 类目 | 4003 | `CATEGORY_CYCLE` | 409 | 改 `parentId` 成环 |
| 属性 | 4004 | `ATTRIBUTE_REQUIRED` | 400 | 必填属性缺失 |
| 属性 | 4005 | `ATTRIBUTE_NAME_EXISTS` | 409 | **新增**：属性名称已存在（属性池内唯一） |
| 商品 | 4101 | `PRODUCT_NOT_FOUND` | 404 | 商品不存在 |
| 商品 | 4102 | `PRODUCT_STATUS_INVALID` | 400 | **新增**：商品状态值非法 |
| 商品 | 4103 | `PRODUCT_NO_AVAILABLE_SKU` | 400 | **新增**：无可用 SKU 禁止上架 |
| SKU | 4201 | `SKU_NOT_FOUND` | 404 | SKU 不存在 |
| SKU | 4202 | `STOCK_NOT_ENOUGH` | 409 | 条件更新影响行数为 0 |
| 跨服务 | 4301 | `SELLER_UNAVAILABLE` | 403 | **新增**：卖家不存在或已禁用（禁散落文案） |
| 参数 | 4401 | `STATUS_INVALID` | 400 | **新增**：枚举 `from()` 非法值 |
| 参数 | 4402 | `PRICE_INVALID` | 400 | **新增**：价格非正整数 |
| 参数 | 4403 | `STOCK_INVALID` | 400 | **新增**：库存为负 |

`GlobalExceptionHandler.toStatus()` 需同步扩展：`4005 → 409`；`4102/4103/4401/4402/4403 → 400`；`4301 → 403`；`4001/4101/4201 → 404`；`4002/4003/4202 → 409`；**新增** `503 → 503`（`SERVICE_UNAVAILABLE`）。

---

## 7. 各步施工清单（逐条执行，禁止跨步）

### 7.1 第 1 步：领域模型与错误码

**新增**

| 文件 | 要点 |
|---|---|
| `domain/aggregate/product/valueobject/Price.java` | `Long` 分；`of(Long)` 校验 null/≤0 → `PRICE_INVALID`；`minus/compare` 可选 |
| `domain/aggregate/product/valueobject/Stock.java` | `Integer`；`of(Integer)` 校验 <0 → `STOCK_INVALID`；`deduct(int)` 返回新 `Stock`，不足抛 `STOCK_NOT_ENOUGH` |
| `common/enums/category/CommonStatusEnum.java` | `ENABLED(1,"启用")/DISABLED(0,"禁用")`，携带 `code`+`message`；`from(Integer)` 非法抛 `STATUS_INVALID` |
| `common/enums/product/ProductStatusEnum.java` | `DRAFT("DRAFT","草稿")/ON/OFF`，`code` 与落库值、契约值一致；`from(String)` 非法抛 `PRODUCT_STATUS_INVALID` |
| `common/exception/ProductServiceErrorCode.java` | 见第 6 节全表；`getCode()/getMessage()` |
| `common/domain/constants/PageConstants.java` | 默认页码/条数 + `MAX_SIZE=100` |
| `common/domain/response/ApiResponse.java` | 从 `common/api` 迁入，纯字段 |
| `common/domain/dto/PageResult.java` | 从 `common/api` 迁入 |
| `common/util/ResponseUtil.java` | `success(data)/success()/error(code,msg)` |

**移动 / 改造（不改签名，只改位置与类型）**

| 从 | 到 |
|---|---|
| `domain/model/BaseEntity.java` | `domain/aggregate/BaseEntity.java` |
| `domain/model/category/Category.java` | `domain/aggregate/category/root/Category.java`（`status: CommonStatusEnum`） |
| `domain/model/attribute/AttributeTemplate.java` | `domain/aggregate/attribute/root/AttributeTemplate.java`（聚合根改为「属性池」：`name/options/skuDimension + bindings: List<CategoryAttribute>`） |
| —（新增，**归属待迁**） | `CategoryAttribute`（关系实体：`categoryId/attributeId/required/sort`）——按 D12 应落在 `domain/aggregate/category/entity/`，当前还在 `attribute/entity/`，见 D15 |
| `domain/model/product/Product.java` | `domain/aggregate/product/root/Product.java`（`status: ProductStatusEnum`） |
| `domain/model/product/Sku.java` | `domain/aggregate/product/entity/Sku.java`（`price: Price`、`stock: Stock`） |
| `domain/repository/{Category,AttributeTemplate,Product,Sku}Repository.java` | `domain/aggregate/<聚合>/repository/`（只搬位置，方法签名第 5 步再补） |
| `common/exception/BizException.java` | 只保留枚举构造；删除 `int` 构造 |
| `application/config/GlobalExceptionHandler.java` | 换枚举 + 扩 `toStatus` |
| `client/**` 与 `application/facade/ProductFacadeImpl.java` | 仅改 `ApiResponse/PageResult` 的 import 路径 |
| `common/exception/ProductServiceErrorCode.java` | `4005` 文案改为「属性名称已存在」（属性池内唯一，不再限定同一类目） |

**测试**：`PriceTest`、`StockTest`（非法入参精确断言 `BizException` 的 `ErrorCode`）。

**DoD**：`domain` 下不再存在 `model` 包；全仓无 `common/api/ErrorCode` 引用；`Sku` 不再有裸 `Long price`。

**验收**：

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
MVN=/opt/homebrew/bin/mvn
$MVN -o -B -f product-service/pom.xml -DskipTests compile
$MVN -o -B -f product-service/pom.xml -pl product-service-domain -am test
```

### 7.2 第 2 步：client 对外契约冻结

| 改动 | 要点 |
|---|---|
| `CategoryUpdateRequest` **补 `parentId`** | 语义：`null` = 不改父类目；`0` = 升为顶级；其他 = 改父并触发防环 |
| 新增 `CategoryAttributeBindRequest` | `{attributeId, required, sort}`；外层 `CategoryAttributesSaveRequest{categoryId, attributes}`，用于 `POST /api/categories/attributes/save`（全量覆盖） |
| 新增 `CategoryAttributeResponse` | 关系字段 + 属性定义回填（`attributeName/options/skuDimension`），供 `POST /api/categories/attributes/list` |
| `AttributeTemplateCreateRequest` **去掉 `categoryId`/`required`** | 属性池不再直接属于某个类目（D12）；必填性移到绑定请求里 |
| `AttributeTemplateResponse` **去掉 `categoryId`/`required`** | 同上 |
| `AttributeTemplateRepository` 语义变化 | `listByCategoryId` → `findByIds(Collection<Long>)`；按类目查属性改走 `CategoryAttributeRepository` |
| `ProductFacade.page` **补 `categoryId`** | 可选参数，与 `keyword`/`status` 组合过滤 |
| `SkuRequest.spec` | 补注释：销售属性组合，格式 `颜色:白;尺码:M` |
| `ProductResponse.status` | 保持 `String`（D8），由 Converter 转枚举 |
| 全部 `Request` | 补齐 `@NotBlank/@NotNull/@Min/@Size`，错误码交由 `@Valid` → `PARAM_ERROR` |

**DoD**：§7 的 14 个方法签名与路径全部冻结（**全 POST，无路径变量**），写进 PR 描述；此后任何人改契约必须走评审。

**冻结结果（2026-12-15）**：`ProductFacade` 14 个 `@PostMapping`；Request 11 个（Category 5 / Attribute 2 / Product 3 / Internal 1 共用 `ProductIdRequest`）；Response 5 个（Category / CategoryAttribute / AttributeTemplate / Product / Sku）。`ProductFacadeImpl` 已改为 `@Service` 占位，**在 11 步之前没有 HTTP 入口**（属预期）。

**验收**：`$MVN -o -B -f product-service/pom.xml -pl product-service-client -am -DskipTests compile`

### 7.3 第 3 步：应用编排接口

| 新增 | 方法（只给签名） |
|---|---|
| `application/facade/cmd/CategoryCmdFacade` | `Category create(Category)`、`Category update(Long, Category)` |
| `application/facade/cmd/AttributeTemplateCmdFacade` | `AttributeTemplate create(AttributeTemplate)` |
| `application/facade/cmd/ProductCmdFacade` | `Product publish(Product)`、`void onShelf(Long)`、`void offShelf(Long)`、`void deductStock(Long skuId, Integer quantity)` |
| `application/facade/query/CategoryQueryFacade` | `List<CategoryResponse> tree()`、`Category detail(Long)` |
| `application/facade/query/AttributeTemplateQueryFacade` | `List<AttributeTemplate> list(Long categoryId)` |
| `application/facade/query/ProductQueryFacade` | `ProductResponse detail(Long)`、`PageResult<ProductResponse> page(...)`、`Sku skuDetail(Long)` |

**DoD**：按 D21，Cmd/Query 签名**直接用 client 的 `Request` / `Response`**（规范 §三.2 把 Facade 与 Cmd/Query 归为同一类对外签名）；**不得**出现 `VO`/`PO`；DomainFacade 及其以下才用 `Domain`。

### 7.4 第 4 步：领域门面与领域服务签名

| 新增 | 内容 |
|---|---|
| `application/facade/domain/CategoryDomainFacade` | `create/update/detail/listAll/overwriteAttributes` |
| `application/facade/domain/AttributeTemplateDomainFacade` | `create/listByCategory` |
| `application/facade/domain/ProductDomainFacade` | `create/detail/page/onShelf/offShelf/skuDetail/deductStock` |
| `domain/service/CategoryDomainService` | 静态：`checkNameDuplicate(siblings, name)`、`checkParentEnabled(parent)`、`calculateLevel(parent)`、`validateNoCycle(id, newParentId, Function<Long, Category> loader)` |
| `domain/service/AttributeTemplateDomainService` | 静态：`checkNameDuplicate(existings, name)`、`validateCategory(category)` |
| `domain/service/ProductDomainService` | 静态：`validatePublish(product, category, templates)`、`validateOnShelf(product, templates)`、`expandSpecs(Map<String,List<String>>)` → `List<String>` |

**DoD**：`domain/service` 只依赖 `common` 与 `domain`，**不得**出现 `Repository` 注入（规则类无状态、参数由上层传入）。

### 7.5 第 5 步：仓储契约与数据表

| 模块 | 内容 |
|---|---|
| `domain/aggregate/*/repository/` | 补方法：`findBy*` 返 `Optional`、集合返空集合不返 null、`update(Long, Consumer<T>)`、`deductStock(Long, Integer)` 返 `boolean` 或 `int` |
| `infrastructure/db/entity/*PO` | 4 张表 PO，字段与 DDL 一一对应，`createdAt/updatedAt` 用 `Long` |
| `infrastructure/db/mapper/*Mapper` | **空接口** `extends BaseMapper<*PO>` |
| `infrastructure/config/MybatisPlusConfig` | 照 user-service |
| `server/src/main/resources/schema.sql` | 按 TECH §5.6 索引评审建 5 个非主键索引 + `sku.status` 默认 1 |

```sql
-- 4 个唯一索引（同时承担唯一约束与左前缀等值查询）
CREATE UNIQUE INDEX uk_category_parent_name ON category(parent_id, name);
CREATE UNIQUE INDEX uk_attribute_name ON attribute(name);
CREATE UNIQUE INDEX uk_category_attribute ON category_attribute(category_id, attribute_id);
CREATE UNIQUE INDEX uk_sku_product_spec ON sku(product_id, spec);
-- 唯一真正需要单独建的复合索引
CREATE INDEX idx_product_category_status ON product(category_id, status);
-- 刻意不建：category(status,sort)（表小）、product.status（基数 3）、product.name/attribute.name（前置模糊）、
--           category_attribute.attribute_id（本期无反查接口）、sku(product_id)（被唯一索引左前缀覆盖）
```

> D12 生效后表结构变化：`attribute_template` 拆为 **`attribute`**（属性池：`name/options/sku_dimension`）+ **`category_attribute`**（关系：`category_id/attribute_id/required_flag/sort`）。
>
> **已用 H2 实库验证（2026-12-15）**：建表成功 5 张（`category` / `attribute` / `category_attribute` / `product` / `sku`）；非主键索引共 **5 个**（4 个 `uk_*` + `idx_product_category_status`），逐条判断见 TECH §5.6；重复插入同级同名类目返回 `23505`，证明「先查一次 + 唯一索引兜底 → 409」链路成立。

**DoD**：唯一索引存在 → `DuplicateKeyException` → `GlobalExceptionHandler` → 409，形成「先查一次 + 唯一索引兜底」闭环。

**验收**：`$MVN -o -B -f product-service/pom.xml -pl product-service-server -am -DskipTests package` 后起服务，H2 控制台看到 3 个唯一索引。

### 7.6 第 6 步：跨服务能力接口

| 新增 | 内容 |
|---|---|
| `domain/ability/user/UserAbility` | `SellerInfo verifySellerEnabled(Long sellerId)` |
| `domain/aggregate/product/valueobject/SellerInfo`（或 `domain/aggregate/seller/`） | `sellerId/accountId/status`，纯字段 |

**DoD**：`domain` 不出现 `@FeignClient`、不导入 `user-service-client`；异常统一 `SELLER_UNAVAILABLE`（403）。

### 7.7 第 7 步：仓储实现 + 单测

| 新增 | 要点 |
|---|---|
| `infrastructure/db/converter/{Category,AttributeTemplate,Product,Sku}POConverter` | `@Mapper(builder=@Builder(disableBuilder=true))` + 静态 `INSTANCE`；`attributes/options` 的 JSON 转换写 `default`/`@AfterMapping`，**禁** `java(...)` |
| `infrastructure/db/repository/{Category,AttributeTemplate,Product,Sku}RepositoryImpl` | 构造器注入 Mapper；`save` 回填自增主键；`update(id, consumer)` 走差异局部更新 |
| `SkuRepositoryImpl.deductStock` | **表达式更新**：`LambdaUpdateWrapper.setDecrBy(SkuPO::getStock, qty).set(SkuPO::getUpdatedAt, now).eq(...).ge(SkuPO::getStock, qty).eq(SkuPO::getStatus, 1)` → 影响行数 > 0；**禁用 setSql 手写 SQL 片段**（D24），Mapper 保持空接口 |
| 注意（D12/D25 影响） | 属性侧**只开一个仓储** `AttributeTemplateRepository`（属性池 CRUD）；类目-属性关系读写并入 `CategoryRepository`，通过 `findById(id, withAttributes)` / `findAll(withAttributes)` 开关加载，**不单独开关系仓储、不单独开关系查询方法** |
| 单测 | 5 个 Converter 单测（覆盖 null 与序列化分支）+ RepositoryImpl Mockito 单测（校验只 set 变化字段、扣库存影响行数判定） |
| 契约微调（第 7 步执行中） | `SkuRepository` 去掉 `saveAll`：同一聚合不能有两条写路径，SKU 写入统一并入 `ProductRepository.save`（同事务），`SkuRepository` 只留 `findById` + `deductStock` |

**DoD**：全仓无 `updateById(整个po)` 覆盖写；条件更新用 `LambdaUpdateWrapper` 表达式（D24），**全仓不出现 `setSql`**；聚合子集合通过查询开关加载且永不为 null（D25）；**落库后必须把主键与审计字段回填到领域对象**（`save` / `saveAttributes` 一律回填，禁止只写 PO——本次 `saveAttributes` 就漏过一处，靠字段级断言才暴露）。

### 7.8 第 8 步：Feign 能力实现 + Token 透传

> **前置**：先完成 G2 的打包动作（见第 8 节），`user-service-client` 装进本地仓库。

| 新增 | 要点 |
|---|---|
| `product-service-infrastructure-port/pom.xml` | **只在此模块**加 `user-service-client` 依赖 |
| `product-service 根 pom.xml` | `dependencyManagement` 补 `user-service-client` 版本；补 mybatis-plus/mapstruct 版本属性 |
| `infrastructure-port/.../rpc/user/UserProxy` | `@FeignClient` 复用对方 `SellerFacade`（**不要**自己写一套 HTTP） |
| `infrastructure-port/.../rpc/user/UserRpcConverter` | 把对方的 `ApiResponse` 映射为自己的结果；**禁止**把外部 `ApiResponse` 泄漏到 client/application 层 |
| `infrastructure-port/.../rpc/user/UserAbilityImpl` | 校验 `code!=0` 与 `status!=1` → 抛 `SELLER_UNAVAILABLE` |
| `infrastructure-port/.../config/FeignAuthInterceptor` | `RequestInterceptor` 从 `RequestContextHolder` 取 `Authorization`，**空值不写 header**；无请求上下文（定时任务/测试）直接跳过 |
| `server/pom.xml` | 补 `spring-cloud-starter-loadbalancer`，否则启动报 `No Feign Client for loadBalancing defined` |
| `server` 启动类 | `@EnableFeignClients(basePackages = "com.xingyun.training.user.client.facade")` |
| 单测 | `UserAbilityImplTest` 三例：正常 / 禁用 / 不存在（Mockito） |

**DoD（离线可执行，不依赖 `dependency:tree` 插件）**：

```bash
# 声明层：domain / client 的 pom 不得出现依赖
grep -c 'user-service-client' product-service/product-service-domain/pom.xml   # 0
grep -c 'user-service-client' product-service/product-service-client/pom.xml   # 0
# 代码层：domain / client 源码不得出现上游包名
grep -rc 'com\.xingyun\.training\.user' product-service/product-service-domain/src/main | awk -F: '{s+=$2} END {print s+0}'  # 0
# 正向：port 声明且能编译
grep -c 'user-service-client' product-service/product-service-infrastructure-port/pom.xml  # 1
```

> 注意：`mvn dependency:tree` 在离线模式下会因插件未缓存而失败，此时 `grep -c` 会静默返回 0 —— **用“命令是否成功”和“计数是否为 0”必须分开判断**，否则会得到假绿。

### 7.9 第 9 步：领域门面/服务实现 + 单测

- 3 个 `*DomainFacadeImpl`：单聚合原子能力组合、判空抛 `BizException`、跨聚合字段 `enrich`；
- 3 个 `*DomainService` 规则体：同级重名 4002、父类目禁用/不存在 4001、成环 4003、必填缺失 4004、无可用 SKU 4103、价格非正 4402；
- 单测：`CategoryDomainServiceTest`（含成环 3 种路径：自指、指向子孙、已有环）、`ProductDomainServiceTest`、`AttributeTemplateDomainServiceTest`。

> **已执行 2026-12-16**（commit `a7e6637`）：DoD 全部满足，记录见下方。

**第 9 步执行记录（2026-12-16，commit `a7e6637`，独立 worktree 验证可编译）**

| 产出 | 要点 |
|---|---|
| `application/facade/domain/impl/CategoryDomainFacadeImpl` | create/update/getById/listAll/overwriteAttributes；创建补齐 `level/sort/status`；改父**只在父真的变了才追溯父链**（防成环），再重算自身 level；属性关系全量覆盖，差集即解绑 |
| `application/facade/domain/impl/AttributeTemplateDomainFacadeImpl` | create/getById/findByIds/list；名称唯一 4005；`skuDimension` 缺省 false；`findByIds` 空集合**不查库**；属性不存在用 404（D28） |
| `application/facade/domain/impl/ProductDomainFacadeImpl` | create/getById/page/updateStatus/getSku/deductStock；状态非法 4102；扣库存影响行数 0 时**先判存在性**区分 4201 / 4202（§11.8） |
| `domain/service/CategoryDomainService` | `checkSiblingName` / `checkParent` / `calculateLevel` / `checkNoCycle`——成环三路径：自指、指向子孙、脏数据已有环（后者靠 visited 集合，不死循环） |
| `domain/service/AttributeTemplateDomainService` | `checkNameUnique`（4005）/ `fillDefaults`（skuDimension 缺省 false） |
| `domain/service/ProductDomainService` | `validatePublish`（4001/4004/4103/4402/4403）/ `validateOnShelf`（追加「至少 1 个启用 SKU」4103） |
| 单测 | domain +27（Category 12 / Attribute 5 / Product 10）；application +40（Category 16 / Attribute 8 / Product 16）；application 模块新增 `spring-boot-starter-test`（test scope） |

**DoD 核对（命令输出为证）**

| 检查项 | 命令要点 | 结果 |
|---|---|---|
| domain 不注入 Repository | `grep -rn "Repository" domain/service` | 1 处，且是 Javadoc 里「不注入 Repository」的声明 |
| 无残留 TODO 占位 | `grep -rc "UnsupportedOperationException" domain/service + facade/domain` | 0 |
| DomainFacade 不互调 | 在 impl 目录 grep 其他 DomainFacade 名称 | 0（只引用各自接口） |
| 事务位置（本步不该出现） | `grep -rc "Transactional" facade/domain/impl` | 0（留给第 10 步 CmdFacadeImpl） |
| 全量测试 | `mvn -o -B -f product-service/pom.xml test` | **134 绿**（domain 42 / application 40 / infrastructure 39 / port 12 / server 1） |
| commit 独立可编译 | `git worktree add --detach /tmp/w2s2-step9 a7e6637` + `mvn -pl domain,application -am test` | BUILD SUCCESS，42 + 40 绿 |

**下一轮所需输入（第 10 步）**：① `ProductCmdFacade` / `CategoryCmdFacade` / `AttributeTemplateCmdFacade` 三个接口（第 3 步冻结）；② 第 9 步的 3 个 DomainFacadeImpl；③ 请求↔领域转换器放在第 11 步还是第 10 步（默认第 10 步内联 `*RequestConverter`，按 D21）；④ `@Transactional` 只加在 CmdFacadeImpl 写方法、禁 `this.xxx()` 自调用。

### 7.10 第 10 步：Cmd/Query 实现 + Mockito 单测

- `*CmdFacadeImpl` 标 `@Transactional`（**只加在写方法**），多聚合写入同事务；
- **禁止** `this.xxx()` 自调用（事务代理失效）；
- Mockito 单测必含副作用阻断：卖家禁用时 `verify(productRepository, never()).save(any())`（按第 10 步分层已改写为 `verify(productDomainFacade, never()).create(any())`，见 D38）。

> **已执行 2026-12-16**（commit `378b2f1`）：DoD 全部满足，记录见下方。

**第 10 步执行记录（2026-12-16，commit `378b2f1`，独立 worktree 验证可编译）**

| 产出 | 要点 |
|---|---|
| `application/facade/cmd/impl/CategoryCmdFacadeImpl` | create/update/saveAttributes；**先判类目存在（4001）→ 再批量校验属性存在（404）→ 最后覆盖保存**，顺序错了错误码就会串；`@Transactional(rollbackFor=Exception.class)` 只在这 3 个写方法 |
| `application/facade/cmd/impl/AttributeTemplateCmdFacadeImpl` | create；名称唯一 4005 与默认值仍由第 9 步领域层保证，本类只做转换 + 事务 |
| `application/facade/cmd/impl/ProductCmdFacadeImpl` | create：卖家启用（4301）→ 类目启用（4001）→ 必填属性（4004）→ SKU/价格/库存（4103/4402/4403）→ 落库 DRAFT；onShelf 复检后置 ON；offShelf 置 OFF；deductStock 委托领域门面 |
| `application/facade/query/impl/CategoryQueryFacadeImpl` | tree：1 次 `listAll` + 节点 Map 再遍历挂 children（O(N)，父节点缺失按根处理）；listAttributes：1 次 IN 批量 enrich |
| `application/facade/query/impl/AttributeTemplateQueryFacadeImpl` | list：keyword 空白归一为 null，不做无效过滤 |
| `application/facade/query/impl/ProductQueryFacadeImpl` | detail / page / skuDetail；page 把 page<1 归一 1、size<1 归一默认、size>100 截断 100，状态合法性由领域门面按 4102 校验 |
| `application/converter/*`（7 个） | `CategoryRequestConverter`/`AttributeTemplateRequestConverter`/`ProductRequestConverter` 负责 Request→Domain（`Price.of`/`Stock.of` 包装值对象）；`CategoryConverter`/`AttributeTemplateConverter`/`ProductConverter`/`CategoryAttributeConverter` 负责 Domain→Response（价格库存拆回 Long/Integer、属性定义 enrich） |
| 单测 | application +28（CategoryCmd 6 / AttributeCmd 2 / ProductCmd 10 / CategoryQuery 4 / AttributeQuery 2 / ProductQuery 4），含**副作用阻断**与 `@Transactional` 位置反射断言 |

**DoD 核对（命令输出为证）**

| 检查项 | 命令要点 | 结果 |
|---|---|---|
| `@Transactional` 只在 Cmd 写方法 | `grep -rc "Transactional" facade/cmd/impl \| facade/query/impl \| facade/domain/impl` | cmd 12（8 个注解 + 3 个 import + 1 处 Javadoc）；query 0；domain 0 |
| 无 `this.xxx()` 自调用 | `grep -rn "this\." facade/cmd/impl facade/query/impl` | 11 处**全部是构造器赋值**，无公共方法自调用 |
| 无同层互调 | `grep -rc "CmdFacade" facade/query/impl`；`grep -rc "QueryFacade" facade/cmd/impl` | 0 / 0 |
| 副作用阻断 | `grep -rn "never()).create" application/src/test` | 3 处（含卖家禁用、缺必填属性、未登录三例） |
| 全量测试 | `mvn -o -B -f product-service/pom.xml test` | **162 绿**（domain 42 / application 68 / infrastructure 39 / port 12 / server 1） |
| commit 独立可编译 | `git worktree add --detach /tmp/w2s2-step10 378b2f1` + `mvn -pl application -am test` | BUILD SUCCESS，42 + 68 绿 |

**下一轮所需输入（第 11 步）**：① 14 个契约方法（第 2 步冻结）；② 本步 6 个 Cmd/Query Facade；③ 静态 `*VOConverter`（出入参 VO）与 Controller 三个（D17）；④ `ProductFacadeImpl` 去 `@RestController` 只留 `@Service`；⑤ 并发测试落 `server` 模块，`@SpringBootTest` + H2，禁止 Mock 数据库。

### 7.11 第 11 步：Controller / FacadeImpl 收口 + 并发 test

| 新增 | 要点 |
|---|---|
| `application/controller/{Category,AttributeTemplate,Product}Controller` | **只 3 个**（D17）；`@Valid` + `*RequestConverter` / `*VOConverter`，零业务逻辑；内部 SKU 两个接口挂 `ProductController`（无类级前缀，方法写全路径） |
| `application/domain/request|response/**VO` | 出入参 VO，**不见** `Domain`/`PO` |
| `application/facade/impl/ProductFacadeImpl` | **删掉 `@RestController`**，只留 `@Service`，薄封装路由到 Cmd/Query；**Controller 只依赖它，不得越层** |
| `application/converter/{*RequestConverter,*VOConverter,*Converter}` | 静态 `INSTANCE`；100% 单测 |
| `server/.../StockDeductConcurrencyTest` | `@SpringBootTest` + 内存 H2 + 双 `CountDownLatch` + 10 线程；断言成功 1、失败 9、库内 `stock=0`、异常码 `4202` |

**G3 验收**：

```bash
$MVN -o -B -f product-service/pom.xml clean test
```

**第 11 步执行记录（2026-12-16，commit `b7417dc`，独立 worktree 验证可编译）**

| 产出 | 要点 |
|---|---|
| `application/controller/CategoryController` | 类级前缀 `/api/categories` + 5 个方法；全流程 `@Valid RequestVO → RequestConverter → ProductFacade → VOConverter → ResponseVO`，零业务逻辑 |
| `application/controller/AttributeTemplateController` | 类级前缀 `/api/attribute-templates` + 2 个方法 |
| `application/controller/ProductController` | **无类级前缀、方法写全路径**（D17）：`/api/products/{create,detail,page,on,off}` + `/internal/skus/{detail,deduct}`，内部接口不新开 Controller |
| `application/domain/request|response/**VO`（18 个） | 13 个 RequestVO + 5 个 ResponseVO；字段与校验注解与 client 契约 1:1，**不出现 Domain/PO** |
| `application/converter/*` | 三分工：`*RequestConverter`（VO→Request）、`*VOConverter`（Response→VO，树形 children 递归转换）、`*Converter`（Request→Domain + Domain→Response）；10 个转换器全部静态 `INSTANCE` |
| `application/facade/ProductFacadeImpl` | 删掉占位 `UnsupportedOperationException` 与 `@RestController`，只留 `@Service`，14 个方法统一「路由 Cmd/Query + `ResponseUtil.success`」 |
| `server/.../StockDeductConcurrencyTest` | `@SpringBootTest` + 内存 H2 + 双 `CountDownLatch` + 10 线程；断言成功 1、失败 9、失败码全为 4202、库内 `stock=0` |
| 单测 | application +31（10 个转换器测试类 31 例）、server +1；全量 194 绿 |

**DoD 核对（命令输出为证）**

| 检查项 | 命令要点 | 结果 |
|---|---|---|
| Controller 只有 3 个 | `ls controller/*.java \| wc -l`；`grep -rl @RestController` | 3 / 3 |
| Controller 只依赖 FacadeImpl | `grep -rh "private final" controller` | 3 处全是 `ProductFacade` |
| 无越层调用 | `grep -rc "Repository\|DomainFacade\|CmdFacade\|QueryFacade" controller/*.java` | 1 处命中，且是 Javadoc 里的禁止项说明 |
| 路径与契约一致 | 类级前缀 + 方法级路径展开后与 `@PostMapping` 契约对比 | 契约 14 条、控制器 14 条、`diff` **0 行** |
| FacadeImpl 收口 | `grep -c @RestController ProductFacadeImpl` | 0（唯一命中是 Javadoc 文字） |
| VO 不混层 | `grep -rc "domain.aggregate\|infrastructure" application/domain/{request,response}` | 0 |
| Converter 100% 单测 | 10 个 main 转换器 vs 10 个 `*ConverterTest` | 一一对应，无缺失 |
| 并发测试 | `mvn -pl server -am test -Dtest=StockDeductConcurrencyTest` | 1 例通过：成功 1 / 失败 9 / 4202 / stock=0 |
| 全量测试 | `mvn -o -B -f product-service/pom.xml test` | **194 绿**（domain 42 / application 99 / infrastructure 39 / port 12 / server 2） |
| commit 独立可编译 | `git worktree add --detach /tmp/w2s2-step11 b7417dc` + `mvn -pl server -am test` | BUILD SUCCESS，42+99+39+12+2 全绿 |

**下一轮所需输入（G2/G3）**：① 本机 Nacos + H2（`bash tools/local-infra.sh start`）；② 双服务启动参数见 8.3；③ 三个必现故障（503 / 401 / 403+4301）的造法；④ G3 要的「两张图」（流程图 + 时序图）与 PR 模板。

---

## 8. 门禁与固定命令

### 8.1 环境前置（每次新终端）

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
MVN=/opt/homebrew/bin/mvn
cd /Users/carso/Documents/carso/github/lzu_first_stage
```

### 8.2 G1 评审门禁（1–6 步完成后）

```bash
$MVN -o -B -f product-service/pom.xml -DskipTests compile
$MVN -o -B -f product-service/pom.xml -pl product-service-client -am -DskipTests compile
```

人工核对 8 条：① domain 零框架 ② client 只依赖 common ③ 无同层互调 ④ VO/Request/Domain/PO 未混用 ⑤ 契约与 PRD 一致 ⑥ `BizException` 只用枚举 ⑦ 唯一索引已加 ⑧ `UserAbility` 未引 Feign。

**G1 执行记录（2026-12-15，全部以命令输出为准）**

| 检查项 | 命令要点 | 结果 |
|---|---|---|
| ① domain 零框架 | `grep -rl 'org.springframework\|com.baomidou\|feign' domain/src/main` | 0 个文件 |
| ② client 只依赖 common | `grep -c 'product-service-domain\|product-service-application' client/pom.xml` | 0 |
| ③ 无同层互调 | `grep -rn 'CmdFacade\|QueryFacade' facade/domain` | 0 |
| ④ 分层对象未混用 | `grep -rl 'client.request\|client.response\|ResponseVO\|RequestVO\|class .*PO' domain/src/main` | 0 个文件 |
| ⑤ 契约与 TECH §7 一致 | `grep -c '@PostMapping' ProductFacade.java` | 14 |
| ⑥ `BizException` 只用枚举 | 代码审查（仅 `ProductServiceErrorCode` 构造） | 通过 |
| ⑦ 索引 | H2 实库 `information_schema.indexes` | 5 个非主键索引（4 uk + 1 复合），无冗余（TECH §5.6） |
| ⑧ `UserAbility` 未引 Feign | `grep -rc 'FeignClient\|RestTemplate\|WebClient\|http://' domain/.../ability/user` | 0 |
| 附：错误码数量 | `grep -c '^    [A-Z_]*(.*, "' ProductServiceErrorCode` | 21 |
| 附：全量测试 | `mvn -o -B -f product-service/pom.xml test` | 16 绿 |

### 8.3 G2 联调门禁（打包 + 双服务 + 排错）

```bash
# 1) 打包 client 到本地仓库（关键前置，未做过）
$MVN -o -B -f user-service/pom.xml -pl user-service-client -am install -DskipTests
ls /Users/carso/documents/carso/mvnRepo/com/xingyun/training/user-service-client/1.0.0-SNAPSHOT/

# 2) 依赖边界断言（离线可用；dependency:tree 插件离线会失败，不能用）
grep -c 'user-service-client' product-service/product-service-domain/pom.xml        # 0
grep -rc 'com.xingyun.training.user' product-service/product-service-domain/src/main | awk -F: '{s+=$2} END {print s+0}'  # 0
grep -c 'user-service-client' product-service/product-service-infrastructure-port/pom.xml  # 1

# 3) 起 Nacos + H2（本机）
bash tools/local-infra.sh start
bash tools/local-infra.sh status

# 4) 起两个服务（两个终端）
LOCAL_NACOS_DISCOVERY_ENABLED=true \
NACOS_USERNAME=nacos \
NACOS_PASSWORD="$(cat "$(bash tools/local-infra.sh path)/nacos-password")" \
java -jar user-service/user-service-server/target/user-service-server-1.0.0-SNAPSHOT.jar --spring.profiles.active=local

LOCAL_NACOS_DISCOVERY_ENABLED=true \
NACOS_USERNAME=nacos \
NACOS_PASSWORD="$(cat "$(bash tools/local-infra.sh path)/nacos-password")" \
java -jar product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar --spring.profiles.active=local
```

**三个必现故障（课堂演示「排错」环节）**

| 现象 | 含义 | 讲什么 |
|---|---|---|
| `LoadBalancer does not contain an instance for the service user-service` | 503，下游未注册 | Nacos 没注册上 / group 不一致 |
| 401 | Feign 没透传 `Authorization` | `RequestInterceptor` 缺失或取不到请求上下文 |
| 403 + `4301` | 卖家被禁用 | 业务拒绝要向上传递，不能吞成 500 |

### 8.4 G3 交付门禁

```bash
$MVN -o -B -f product-service/pom.xml clean test
git log --oneline main..HEAD   # 11 个 step commit 即顺序证据
```

### 8.5 G2 / G3 执行记录（2026-12-16，本机实测）

**环境**：`bash tools/local-infra.sh start`（Nacos 2.5.5 + H2 TCP 9092）；user 8081 / product 8082 均以 `--spring.profiles.active=local` 启动；`user-service-client` 已 install 到本地仓库。

**联调前提（D44）**：干净空库首次注册卖家 → `accountId = sellerId = 1`；product 拿 token 里的 `userId` 当 `sellerId` 调 Feign。

| # | 用例 | 实测（HTTP / body.code） |
|---|---|---|
| 1 | 注册卖家 + 登录拿 token | 200 / 0 |
| 2 | 建类目（顶级） | 200 / 0，`id=1 level=1` |
| 3 | 建属性（颜色，skuDimension） | 200 / 0 |
| 4 | 绑定必填属性（覆盖保存） | 200 / 0，返回含 `attributeName` enrich |
| 5 | 发布商品（属性齐全） | 200 / 0，`status=DRAFT`，SKU 回填 `id/productId` |
| 6 | 上架 | 200 / 0 |
| 7 | 分页 `status=ON` | 200 / 0，命中 1 条、`status=ON` |
| 8 | 内部 SKU 查询 | 200 / 0，`price=19900 stock=2` |
| 9 | 缺必填属性发布 | **400 / 4004** |
| 10 | 无 token 访问 | **401 / 401**「缺少 token」 |
| 11 | 非法 token 访问 | **401 / 401**「token 无效或已过期」 |
| 12 | 扣库存 1（2→1） | 200 / 0，`data=true` |
| 13 | 再扣 2（余量不足） | **409 / 4202** |
| 14 | 扣不存在的 SKU | **404 / 4201** |
| 15 | 卖家禁用后发布 | **403 / 4301** |
| 16 | user-service 停机后发布 | **503 / 503**「下游服务不可用」 |

**本轮抓到的真实缺陷（已修复，commit `b7fdcbb`）**：第 16 条一开始返回 **500**——`feign.RetryableException`（连接被拒 / `Load balancer does not contain an instance`）落进了 `Exception` 兜底分支。
修复：新增通用码 `SERVICE_UNAVAILABLE(503)`，`GlobalExceptionHandler` 捕获 `FeignException` → 503；复测两种变体（无实例、连接被拒）都返回 503，401/403/4201/4202 分支不受影响。

**G3 交付清单**

| 项 | 状态 | 证据 |
|---|---|---|
| `mvn -o -B -f product-service/pom.xml clean test` | ✅ | 194 绿（domain 42 / application 99 / infrastructure 39 / port 12 / server 2） |
| 并发扣库存测试 | ✅ | `StockDeductConcurrencyTest`：成功 1 / 失败 9 / 失败码全 4202 / `stock=0`（未 Mock 数据库） |
| 两张图 | ✅ | `course/demos/w2-s2/gate3-diagrams.md`：发布判定流程图 + 并发扣库存时序图（按最终代码校对；离线无 mermaid-cli，以 mermaid 源交付） |
| PR | ⏸ 按讲师要求本轮不提交 | 分支 `feat/product_demo`；`git log --oneline main..HEAD` 即 11 步顺序证据 |

**复跑命令**：见 8.1 环境前置 + 8.3 双服务启动；新增负向用例：

```bash
# 下游不可用 → 503（先停 user-service，等 ~10s 让 Nacos 摘实例）
curl -s -w '\nhttp=%{http_code}\n' -X POST http://127.0.0.1:8082/api/products/create \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"503验证","categoryId":1,"attributes":{"颜色":"白"},"skus":[{"spec":"颜色:白","price":100,"stock":1}]}'
```

**PR 描述素材（等指令直接用）**

- 范围：11 步 DDD 落地（domain → client → application → infrastructure → port → server），194 个单测/集成测试全绿；
- 关键决策：D1–D45（见第 5 节），其中 D12/D20/D24/D25（聚合与索引）、D39（转换器三分工）、D43（下游 503）是评审重点；
- 演示点：`StockDeductConcurrencyTest` 1 成功 9 失败、`GlobalExceptionHandler` 的 401/403/4001/4201/4202/503 映射、契约 14 条路径 0 差异；
- 遗留：多卖家需补按 accountId 查 seller（D44）；springdoc 注解（D42）。

---

## 9. AI 协作协议（课堂模板，每轮照此执行）

### 9.1 五段式 prompt 骨架

```text
① 身份与约束：你是本项目后端开发，必须遵守 course/lessons/05-DDD与规范.md 与 user-service 样板。
② 本轮只做第 N 步：只输出【XXX】，不写实现，不越步（第 N+1 步等我确认）。
③ 输入契约：@相关文件（领域模型 / PRD 片段 / 现有骨架）。
④ 禁止清单：不写 @Transactional、不改表结构、domain 不许引 Spring、金额只用 Long 分……
⑤ 交付形状：先给「我的理解 + 我的假设 + 拿不准的 3 个问题」，再给文件清单，最后给验收命令。
```

### 9.2 三条纠偏话术（现场必演一次「AI 跑偏 → 拉回来」）

1. 「停，先别写代码。把你理解的这条需求复述一遍，并列出你打算自行假设的地方。」
2. 「你违反了规范第 X 条（引用原文）。只改这一处，其他一行都不要动，改完告诉我改了哪几行。」
3. 「不要用『应该可以通过』回答。把 mvn 的真实输出贴上来。」

### 9.3 八轮对话剧本（对应 11 步）

| 轮 | 步骤 | 投喂 | 要它产出 | 验收动作 | 典型跑偏 |
|---|---|---|---|---|---|
| R0 | 开场 | 规范 + user-service 目录树 + PRD 三条目标 | 分层/命名/测试命令确认表 + 它要问的 3 个问题 | 纠正臆造类名包名 | 直接生成代码 |
| R1 | ① | PRD 三聚合 + 值对象要求 | 决策表（聚合根/实体/值对象、字段类型、为何 Price 用 Long） | 揪 `double`、揪把 price 塞进 SPU | 自创品牌/促销字段 |
| R2 | ② | 现有 `ProductFacade` + `SellerFacade` 样板 | 契约冻结清单（补 parentId、补 page.categoryId） | 是否改了别人路径/返回类型 | 改成 `Result<T>`、加 `@RestController` |
| R3 | ③④⑤⑥ | 前两轮结论 + schema | 只出接口 + 缺的唯一索引 | 签名与 client 一致；domain 零框架 | 顺手把实现写了 |
| R4 | 打包 | 两个 pom | 精确 pom 片段 + 只在 port 加依赖 + `@EnableFeignClients` | `dependency:tree` 断言 domain 干净 | 依赖加到 domain/application |
| R5 | ⑦⑧ | PO/Mapper + `SmsProxy` 样板 | Converter/RepositoryImpl/UserProxy/RequestInterceptor | 两个 `ApiResponse` 是否混用；空 token 是否塞 null | 直接返回外部 `ApiResponse` |
| R6 | ⑨⑩ | 已实现下层 | DomainFacadeImpl + CmdFacadeImpl | 事务位置；有无 `this.` 自调用 | 在 Controller 开事务 |
| R7 | ⑪ | 契约 + 并发要求 | Controller/VO/Converter + 四层单测 + 10 线程 test | 断言是否真断业务字段；是否 Mock 数据库 | 只断言 `assertNotNull` |
| R8 | 收口 | `git diff main` | 8 条红线自查表 + 最可能出事的 3 处 | 挑一处让它改，验证「只改这一处」 | 顺手格式化刷屏 |

### 9.4 两段必须原样投屏的 prompt

**R4（打包与边界）**

```text
目标：让 product-service 能调用 user-service 的 SellerFacade，但跨服务依赖只允许出现在 infrastructure-port。
约束：
1) 只改 pom 与必要的配置类，不改任何业务代码；
2) domain 模块的 pom 不许出现 user-service-client；
3) 同时给我验证命令（要能看到 domain 的依赖树里没有 user-service-client）；
4) 先告诉我你打算改哪几个文件、每个文件加什么，等我确认再动手。
```

**R7（并发测试）**

```text
目标：为 deductStock(skuId, quantity) 写一个 @SpringBootTest + H2 的并发测试，证明 stock=1 时 10 线程只有 1 个成功。
约束：
1) 严禁 Mock 数据库、严禁改断言凑绿；
2) 必须两个 CountDownLatch（起跑 + 等齐），必须用 AtomicInteger 统计成功/失败；
3) 断言三件事：成功=1、失败=9、库里 stock=0，且失败必须是 ErrorCode.STOCK_NOT_ENOUGH；
4) 先给我测试思路和你认为会失败的地方，我确认后再写文件。
```

---

## 10. 课堂 90 分钟剧本（6 幕）

| 幕 | 时间 | 屏幕 | 你做什么 | 学生带走 |
|---|---|---|---|---|
| 0 | 课前 15 分钟 | 三个终端 | 环境变量、`local-infra.sh start`、双服务起来、client 已 install | 端口/进程就绪 |
| 1 | 0–12 | `git log --graph` | 从最新 main 拉 `week2/<姓名>`；讲清周五交什么 | 分支从哪来、commit 怎么拆 |
| 2 | 12–32 | 骨架 vs user-service 对照 + 8 条红线 | **让 AI 当评审员**：两轮对话产出差异清单与契约冻结清单，一行实现都不写 | 契约冻结点 |
| 3 | 32–50 | 三终端 + `dependency:tree` | 打包 client → 只在 port 引用 → UserAbility/UserProxy/RequestInterceptor → 双服务 Nacos → 造 401/403/503 | 污染只到 port 层 |
| 4 | 50–70 | 逐层文件树 | 只做「类目（增/树/改父防环）」+「内部扣库存」两条线 | 每层一个「生成→挑错→跑测试」循环 |
| 5 | 70–82 | `course/demos/w2-interactive-demo.html` 的 t3/t4 | 先跑「先查后改」版本 → `stock=-1`；改条件更新 → 1 成功 9 拦截 | 超卖是看得见的 |
| 6 | 82–90 | PR 模板 + 作业卡 | 拆 commit 推上去、写 PR 描述、发作业卡 | 明晚该干什么 |

> 不要现场敲 11 步全部。**预演分支 + 现场只改 4 个点**（pom 依赖、Feign 拦截器、条件更新 SQL、并发测试），其余用 `git log` / `git checkout` 展示。

---

## 11. 打包与跨服务要点（第 8 步详解）

1. **为什么必须打包**：服务间不能调 Controller，只能复用对方的 `client` 契约包；`SellerFacade` 上已有 `@FeignClient(name = "user-service")`，product 只是复用契约 + 由 Nacos 解析地址。
2. **打包命令**：`$MVN -f user-service/pom.xml -pl user-service-client -am install -DskipTests`（`-am` 会连带安装 `user-service-common`）。
3. **依赖只加在 port**：`product-service-infrastructure-port/pom.xml`；根 pom 的 `dependencyManagement` 补版本。
4. **Feign 扫描**：`@EnableFeignClients(basePackages = "com.xingyun.training.user.client.facade")`——对方包名不是自己的，必须显式指定。
5. **两个 `ApiResponse` 不是同一个类**（`…user.common.domain.response.ApiResponse` vs `…product.common.domain.response.ApiResponse`）：`UserProxy` 必须显式映射，禁止直接向上返回。
6. **Token 透传**：`RequestInterceptor` 从 `RequestContextHolder` 取 `Authorization`，空值不写 header；product 的 `WebMvcConfig` 拦 `/api/**` 与 `/internal/**`，所以 W3 的 pay 调它也要带 token。
7. **Nacos 双环境**：课堂用本机（group `LZU_LOCAL`，`LOCAL_NACOS_DISCOVERY_ENABLED=true`）；`test-lz` 是**发布到测试环境**用的（集群内 DNS，namespace `test`，group `DEFAULT_GROUP`）。product 需补一份 `bootstrap-test-lz.yml`，Data ID 改 `product-service.yml`。
8. **条件更新**：`UPDATE sku SET stock = stock - ? WHERE id = ? AND stock >= ? AND status = 1`；**用 `LambdaUpdateWrapper#setDecrBy` 表达、不拼 SQL 字符串**（D24）；影响行数 0 时必须**先判存在性**区分 4201 / 4202，禁止静默 `return false`。

---

## 12. 风险与降级预案

| 风险 | 触发 | 降级方案 |
|---|---|---|
| `mvn install` 拉不到依赖 | 内网 nexus / 外网抖动 | 本地仓库 12G，多数依赖已在；课前 `-o` 预跑一遍；真挂则贴「已成功安装」录屏 + 讲原理 |
| Nacos 起不来（首次需下载 2.5.5） | 无外网 | `UserProxy` 用 `url=` 直连 8081，只讲注册发现作用 + 控制台截图 |
| `test-lz` 不可达 | 课堂不在集群网内 | 明确话术：课堂走本机 Nacos，`test-lz` 是发布环境 |
| 端口冲突 | 8081/8082 被占 | `lsof -i :8082` 先清；或 `--server.port` 临时改 |
| 编译期 MapStruct + Lombok 顺序错 | 缺 `lombok-mapstruct-binding` | 典型「AI 写对了但 Maven 配错」教学点：编译过但字段不映射 |
| 时间超支 | 幕 4 想写全 12 接口 | 只做两条竖切，其余划到作业 |

---

## 13. 附录：关键文件索引

| 用途 | 路径 |
|---|---|
| 规范（唯一权威顺序） | `course/lessons/05-DDD与规范.md` §五.3 |
| W2 周计划 | `course/weeks/W2-商品域与跨服务调用.md` |
| 商品域速查 | `course/lessons/02-商品域.md` |
| 商品 PRD | `product-service/docs/PRD.md` |
| 样板工程 | `user-service/`（尤其 `SellerFacade`、`SellerRepositoryImpl`、`SmsProxy`） |
| 待补骨架 | `product-service/product-service-application/.../ProductFacadeImpl.java` |
| 建表脚本 | `product-service/product-service-server/src/main/resources/schema.sql` |
| 测试环境配置 | `user-service/.../bootstrap-test-lz.yml` |
| 本机基础设施 | `tools/local-infra.sh`、`tools/README.md` |
| 交互演示页 | `course/demos/w2-interactive-demo.html`（t1 建树 / t2 防环 / t3 并发 / t4 Nacos 排障） |
| S1 录音转写 | `/Users/carso/Downloads/需求评审、骨架补齐指南与数据结构回收.txt` |

