# pay-service-infrastructure-port

W3 在这里补跨域调用：

- ProductProxy：调 product-service 的 ProductFacade（查 SKU、扣库存）
- ProductAbilityImpl：实现 domain 的 ProductAbility
- UserProxy：调 user-service 的 UserFacade（查买家）
- UserAbilityImpl：实现 domain 的 UserAbility

调用链：

~~~text
OrderDomainFacade → ProductAdapter → ProductAbility
  → ProductAbilityImpl → ProductProxy → Feign ProductFacade
~~~

当前先留空，W3 周一补。
