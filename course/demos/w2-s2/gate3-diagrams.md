# G3 交付图：发布流程图 + 并发扣库存时序图

> **用途**：G3 交付门禁要求的「两张图」，按第 9–11 步最终代码校对（类名、错误码、事务边界以代码为准）。
> **来源**：`product-service/docs/TECH.md` §5 / §6.3 / §6.4，与本文件一致。
> **渲染**：VS Code（Markdown Preview Mermaid Support）/ GitLab / GitHub 可直接渲染；离线导出可用
> `npx -y @mermaid-js/mermaid-cli -i course/demos/w2-s2/gate3-diagrams.md -o gate3.svg`（需联网）。

---

## 图 1：发布商品判定流程（ProductCmdFacadeImpl.create）

```mermaid
flowchart TD
    A["POST /api/products/create<br/>@Valid ProductCreateRequestVO"] --> B{"Token 有效?"}
    B -->|"否"| B1["401 UNAUTHORIZED<br/>TokenInterceptor"]
    B -->|"是"| C["UserContext.get().getUserId()<br/>得到 sellerId"]
    C --> D{"UserAbility.verifySellerEnabled<br/>Feign → user-service"}
    D -->|"不存在 / 已禁用"| D1["403 / 4301<br/>SELLER_UNAVAILABLE"]
    D -->|"服务不可用"| D2["503 / 503<br/>SERVICE_UNAVAILABLE"]
    D -->|"启用"| E["CategoryDomainFacade.getById(categoryId, true)"]
    E -->|"不存在 / 禁用"| E1["404 / 4001<br/>CATEGORY_NOT_FOUND"]
    E --> F["AttributeTemplateDomainFacade.findByIds(requiredIds)"]
    F --> G["ProductDomainService.validatePublish"]
    G -->|"缺必填属性"| G1["400 / 4004<br/>ATTRIBUTE_REQUIRED"]
    G -->|"无 SKU"| G2["400 / 4103<br/>PRODUCT_NO_AVAILABLE_SKU"]
    G -->|"价格非正"| G3["400 / 4402<br/>PRICE_INVALID"]
    G -->|"库存为负"| G4["400 / 4403<br/>STOCK_INVALID"]
    G -->|"校验通过"| H["ProductDomainFacade.create<br/>SPU + SKU 同事务落库，状态 DRAFT"]
    H --> I["200 ApiResponse&lt;ProductResponseVO&gt;"]

    style D2 fill:#ffe6e6,stroke:#c00
    style H fill:#e6f4ea,stroke:#137333
```

## 图 2：10 线程并发扣库存（条件更新，不超卖）

```mermaid
sequenceDiagram
    autonumber
    participant T as 10 个线程
    participant PC as ProductController
    participant PF as ProductFacadeImpl
    participant CF as ProductCmdFacadeImpl<br/>@Transactional
    participant DF as ProductDomainFacadeImpl
    participant SR as SkuRepositoryImpl
    participant DB as H2 / MySQL

    par 双 CountDownLatch 统一放行
        T->>PC: POST /internal/skus/deduct {skuId, quantity:1}
    end
    PC->>PF: deductStock(StockDeductRequest)
    PF->>CF: deductStock(request)
    Note over CF: 每个线程独立事务
    CF->>DF: deductStock(skuId, 1)
    DF->>SR: deductStock(skuId, 1)
    SR->>DB: UPDATE sku SET stock = stock - 1, updated_at = ?<br/>WHERE id = ? AND stock >= 1 AND status = 1
    Note over DB: 条件更新原子执行：只有 1 个事务影响行数 = 1
    alt 影响行数 = 1
        DB-->>SR: 1
        SR-->>DF: true
        DF-->>CF: 正常返回
        CF-->>PF: Boolean.TRUE
        PF-->>PC: ApiResponse.success(true)
        PC-->>T: 200（1 个线程）
    else 影响行数 = 0
        DB-->>SR: 0
        SR-->>DF: false
        DF->>SR: findById(skuId) 判存在性
        alt SKU 不存在
            DF-->>CF: 404 / 4201
        else 存在但余量不足 / 不可售
            DF-->>CF: 409 / 4202
        end
    end
    Note over DB: 断言：成功 1 / 失败 9 / stock = 0，失败码全部 4202
```
