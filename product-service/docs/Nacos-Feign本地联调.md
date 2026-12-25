# 本机验证 Nacos 服务发现 + OpenFeign 卖家校验

以下两种方式任选一种。只用于开发机上的独立服务，**不要把回环 IP 注册到共享 Nacos**。
这里不使用 VPN、集群 DNS、共享数据库或 Nacos 配置中心。

## 方式一：用 IDEA 和 Swagger 查看每一步

1. 在 Docker Desktop 运行后执行：

   ```powershell
   docker run -d --rm --name w2-nacos -e MODE=standalone -e JVM_XMS=256m -e JVM_XMX=384m -p 127.0.0.1:8848:8848 -p 127.0.0.1:9848:9848 nacos/nacos-server:v2.5.2
   ```

   `8848` 是 HTTP 端口，`9848` 是 Nacos 2.x 客户端使用的 gRPC 端口。等日志显示 `Nacos started successfully` 再启动应用。

2. 在 IDEA 的 **Run → Edit Configurations** 中分别设置，使用 JDK 21：

   | 启动类 | Active profiles | Environment variables |
   | --- | --- | --- |
   | `UserServiceApplication` | `local` | `LOCAL_NACOS_DISCOVERY_ENABLED=true` |
   | `ProductServiceApplication` | `nacos` | 清除 `USER_SERVICE_URL`、`APP_USER_SERVICE_URL` 等直连覆盖 |

   两边默认连 `127.0.0.1:8848`。如换为 `18848`，Docker 同时映射 `19848:9848`，
   两边都设 `LOCAL_NACOS_SERVER_ADDR=127.0.0.1:18848`。`nacos` profile 显式清空
   `app.user-service.url`，避免普通模式的 `USER_SERVICE_URL` 遗留；不要再用命令行或高优先级属性指定该 URL。

3. 启动两边。修改启动参数要重启才生效，**重启会清空默认 H2 内存库**。
   在 [Nacos 控制台](http://127.0.0.1:8848/nacos) 的 public 命名空间检查 `LZU_LOCAL` 分组，
   `user-service`、`product-service` 应分别有一个健康实例。也可以查看本机注册表：

   ```powershell
   foreach ($name in 'user-service','product-service') {
       (Invoke-RestMethod "http://127.0.0.1:8848/nacos/v1/ns/instance/list?serviceName=$name&groupName=LZU_LOCAL").hosts |
           Select-Object serviceName,ip,port,healthy,enabled
   }
   ```

4. 在 [用户 Swagger](http://localhost:8081/swagger-ui/index.html) 注册卖家并登录。
   在 [商品 Swagger](http://localhost:8082/swagger-ui/index.html) 的 **Authorize** 粘贴裸 Token。
   先用 `POST /api/categories` 提交 `{"name":"联调类目"}`，记下 `data.id`。
   用 `POST /api/products` 发布以下商品，把 `categoryId` 换成刚返回的编号：

   ```json
   {"name":"联调商品","categoryId":1,"skus":[{"price":1200,"stock":3}]}
   ```

   记下商品编号，依次调用 `PUT /api/products/{id}/on` 和 `PUT /api/products/{id}/off`，
   每步用 `GET /api/products/{id}` 确认 `DRAFT → ON → OFF`。无需在请求体指定卖家。

5. 完成后先停止自己启动的两个应用，再执行 `docker stop w2-nacos`。

## 方式二：在独立端口自动验收，不重启 IDEA 中的服务

需要 Docker、Maven、`JAVA_HOME` 指向 JDK 21、Python 3.9+。在学习仓库根目录执行 PowerShell。
脚本使用独立 Nacos、两个真实 Java 进程和各自的 H2 内存库。`18081`、`18082`、`18848`、`19848` 必须空闲。

```powershell
foreach ($svc in 'user-service','product-service') {
    mvn -B -f "$svc/pom.xml" compile org.apache.maven.plugins:maven-dependency-plugin:3.6.1:build-classpath '-DincludeScope=runtime' '-Dmdep.outputFile=target/local-nacos.cp'
    if ($LASTEXITCODE) { throw "$svc 编译失败" }
}
$container = docker run -d --rm -e MODE=standalone -e JVM_XMS=256m -e JVM_XMX=384m -p 127.0.0.1:18848:8848 -p 127.0.0.1:19848:9848 nacos/nacos-server:v2.5.2
if ($LASTEXITCODE) { throw "临时 Nacos 启动失败" }
try {
    for ($i = 0; $i -lt 90; $i++) {
        if (docker logs $container 2>&1 | Select-String 'Nacos started successfully') { break }
        Start-Sleep 1
    }
    if ($i -eq 90) { throw "Nacos 未就绪" }
    python -X utf8 product-service/scripts/check_nacos_feign.py
    if ($LASTEXITCODE) { throw "联调失败，请检查两个 server 模块 target/nacos-smoke.log" }
} finally {
    docker stop $container
}
```

脚本故意设置无效的旧直连地址，并先注册买家，使卖家的 `accountId` 与 `sellerId` 不同。
用户应用的 `target/seller-access-*.log` 仅记录方法、路径和状态。排除脚本直接查询身份的一次请求后，
`GET /internal/sellers/current` 应有如下五次调用：

| 商品端操作 | 用户端 HTTP | 预期结果 |
| --- | --- | --- |
| 发布 | 200 | DRAFT |
| 上架 | 200 | ON |
| 禁用卖家后再次发布 | 403 | 不新增 |
| 仍禁用时下架 | 403 | 保持 ON |
| 恢复卖家后下架 | 200 | OFF |

最后脚本关闭临时用户进程，验证发布返回 503、商品总数仍为 1。脚本退出时关闭自己启动的 Java 进程。

## 从代码定位问题

- `ProductCmdFacadeImpl` → `CurrentSellerResolver` → `UserAbilityProvider` → `UserAbilityImpl` → `UserProxy`。
  `UserClientConfiguration` 已精确启用该代理，不需要再全包扫描 `@FeignClient`。
- **401**：确认登录使用当前用户库、两边 JWT 配置一致，`UserFeignConfiguration` 透传原 Bearer 头。
- **403**：检查卖家角色、账号和卖家状态、商品归属。禁用后即使 Token 尚未过期也应拒绝。
- **503**：先检查两个实例的命名空间、组、健康状态和 IP，再检查用户服务接口及响应格式。
  商品启动日志应看到 `For 'user-service' URL not provided` 和 `load-balancing`，说明没有指定直连地址。
  单独看到两个实例已注册不足以证明业务请求真的走了 Feign。
