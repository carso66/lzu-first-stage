# Product 测试环境部署操作

## 1. 这次部署的流程

本地修改并验证 → Git 提交并推送 → 阿里云 Flow 拉取指定分支 → 构建和部署 → 服务器启动 Product → 连接测试 MySQL、注册到 Nacos。

Nacos 负责保存配置和登记服务地址。Java 服务进程由部署环境运行。

根据老师提供的截图，本次使用以下入口。地址及流水线权限仍以老师的实际安排为准。

| 用途 | 地址或配置 |
|---|---|
| Product 流水线 | https://flow.aliyun.com/pipelines/5474692/current |
| Nacos 管理页面，需要课程 VPN | http://nacos.lanzhou.business.xy/nacos |
| 服务器连接 Nacos | nacos.lanzhou-test-mid.svc.cluster.local:8848 |
| Nacos 命名空间 ID | test |
| Nacos 分组 | DEFAULT_GROUP |
| Nacos 配置 Data ID | product-service.yml |
| 服务器连接 MySQL | mysql-0.mysql.lanzhou-test-mid.svc.cluster.local:3306 |
| 本机数据库客户端的 MySQL 入口 | 14.17.81.99:32334 |
| Product 外部访问入口 | http://product-service.lanzhou.business.xy |
| Product Swagger | http://product-service.lanzhou.business.xy/swagger-ui/index.html |

内部域名用于课程服务器网络。本机客户端的公网连接地址与服务器应用连接地址分别使用表中对应项。

`test-lz` 是 Spring 启动配置名称，`test` 是 Nacos 命名空间 ID，`DEFAULT_GROUP` 是服务分组。这三个名称各有用途。此次部署沿用老师分支中的约定。

## 2. 本次增加的项目配置

| 文件 | 职责 |
|---|---|
| product-service-server/pom.xml | 增加 Bootstrap、Nacos Config 和 MySQL JDBC 驱动依赖 |
| product-service-server/src/main/resources/bootstrap.yml | 设置服务名，默认关闭远程配置读取，兼容现有本机启动 |
| product-service-server/src/main/resources/bootstrap-test-lz.yml | 参考老师的 User 配置，在早期确定测试 Nacos 地址、命名空间与分组 |
| product-service-server/src/main/resources/application-test-lz.yml | 导入 product-service.yml，选择 MySQL 驱动，关闭自动初始化与 H2 网页控制台 |

Product 原 application.yml 里有本机 H2 的默认值，因此将 `spring.config.import` 放在 application-test-lz.yml 中，让导入的数据源配置覆盖这些默认值。配置中心与注册中心的连接设置仍在 bootstrap-test-lz.yml。

Nacos 导入没有使用 `optional:`，部署时必须能够读取远程配置。MySQL URL 的备用值为空，缺少数据源配置时不能继续使用原来的 H2 URL。JWT 密钥要求由远程配置或环境变量提供。

## 3. 先确认测试环境的远程配置

打开 Nacos 管理页面，进入命名空间 ID 为 `test` 的配置列表，找到以下配置。

- Data ID 为 `product-service.yml`
- Group 为 `DEFAULT_GROUP`
- 配置格式为 YAML

如果已有该配置，先核对实际数据源和 JWT 配置。共享配置的变更应与老师或部署负责人协调。

下面是所需配置的模板。`${...}` 是部署环境变量，占位符的实际值由流水线或部署平台提供。

```yaml
server:
  port: 8082

spring:
  datasource:
    url: "jdbc:mysql://mysql-0.mysql.lanzhou-test-mid.svc.cluster.local:3306/${PRODUCT_DB_NAME}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: ${PRODUCT_DB_USERNAME}
    password: ${PRODUCT_DB_PASSWORD}
  sql:
    init:
      mode: never
  h2:
    console:
      enabled: false

app:
  jwt:
    secret: ${APP_JWT_SECRET}
```

需要部署负责人确认的变量如下。

| 变量 | 如何确定 |
|---|---|
| PRODUCT_DB_NAME | 老师实际分配给 Product 的库名，本地示例中的 mall_product 不能作为已确认结果 |
| PRODUCT_DB_USERNAME | 老师分配的测试 MySQL 用户名 |
| PRODUCT_DB_PASSWORD | 老师提供的测试 MySQL 密码，放入部署平台的变量管理 |
| APP_JWT_SECRET | 必须与此次联调的 User 服务使用的 JWT 密钥相同 |
| NACOS_USERNAME、NACOS_PASSWORD | Nacos 开启认证时使用老师提供的账号，未开启时可不设 |

如果现有 product-service.yml 已经设置实际数据源值，可以沿用已有配置。上面的变量模板是一种集中管理密码的方式。数据库密码不用写进 Git。

## 4. 确认表结构

服务器配置的 `spring.sql.init.mode` 为 `never`，表结构由部署负责人提前准备。

- 全新空商品库，可以执行 [MySQL 初始建表脚本](sql/init-product-mysql.sql)。先在数据库工具中选中已确认的商品库，再执行脚本。
- 已有商品库，先核对表结构。库存回补新增的表使用 [stock_deduction 增量脚本](sql/V20261224__add_stock_deduction.sql)。
- 老版本若没有 product.seller_id，需要核对后执行 [卖家字段迁移](migrations/w2-product-seller.sql)，并正确回填真实卖家档案 ID。

`src/main/resources/schema.sql` 包含 `DROP TABLE`，是本地测试初始化脚本。测试 MySQL 使用本节的建表或迁移脚本。初始脚本中的 `IF NOT EXISTS` 只跳过已存在的表，不会修补旧表缺少的列。

## 5. 在 IDEA 中检查、提交和推送

1. 打开 Maven 工具窗口，重新加载 Product Maven 项目。
2. 在 product-service 父项目的 Lifecycle 中运行 `clean`，再运行 `package`。`package` 默认会执行测试。
3. 打开 Commit 窗口，查看本次 Product 部署配置和文档的差异，选择本次要提交的文件。
4. 提交信息可以使用 `chore(product): add test-lz deployment configuration`。
5. 使用菜单 Git → Push，将该提交推送到流水线能够读取的远程分支。

仓库根目录对应命令如下。

```powershell
mvn -f product-service/pom.xml clean package
```

生成的运行包位于 `product-service/product-service-server/target/product-service-server-1.0.0-SNAPSHOT.jar`。

## 6. 打开阿里云 Flow 流水线

1. 用之前注册的阿里云账号打开 [Product 流水线](https://flow.aliyun.com/pipelines/5474692/current)。
2. 如提示没有权限，让老师把该账号加入课程云效组织，并授予该流水线所需权限。
3. 查看代码源仓库和构建分支，确认能读到刚刚推送的提交。如果只接受老师仓库的指定分支，应先按课程要求完成 PR 合并。
4. 核对构建目录、构建命令、JAR 产物路径，确认构建的是 product-service。
5. 核对 Java 版本为 21。
6. 核对启动配置包含 `--spring.profiles.active=test-lz`，也可以由环境变量 `SPRING_PROFILES_ACTIVE=test-lz` 提供。
7. 核对上节的数据源、Nacos 认证和 JWT 变量已传给最终运行的应用进程。
8. 核对应用监听端口、容器端口、Service 转发端口与探针配置相匹配。项目默认应用端口为 8082，平台若有其他约定需要一同调整。
9. 按课程流程执行流水线，查看构建日志和部署日志。

老师若已经配置好了构建和部署任务，可直接核对已有设置。此文尚未查看流水线内部任务配置，不能确认它目前默认构建哪个分支、使用什么镜像或部署参数。

Java 进程等效启动命令如下，实际由流水线或容器平台负责执行。

```bash
java -jar product-service-server-1.0.0-SNAPSHOT.jar --spring.profiles.active=test-lz
```

不填写个人电脑的校园网 IP。服务器中 Product 按服务名 `user-service` 发现 User，双方需要使用 `test` 命名空间与 `DEFAULT_GROUP`。若部署平台注入了 Feign 直连地址，需要确认它指向此次测试环境的 User。

## 7. 部署后的核对顺序

1. 日志显示启用 `test-lz` 配置，并加载 `product-service.yml`。
2. 日志显示应用启动成功，无数据库连接、SQL 或 Nacos 注册错误。
3. Nacos 的 `test` → `DEFAULT_GROUP` 下能找到健康的 `product-service` 实例。
4. 从可访问课程环境的浏览器打开 [健康检查](http://product-service.lanzhou.business.xy/actuator/health)，预期为 `UP`。
5. 打开 [Swagger](http://product-service.lanzhou.business.xy/swagger-ui/index.html)，确认商品、SKU 查询、扣减和回补接口都存在。
6. 使用同一测试环境的 User 登录，拿到新的 Token，再执行类目、模板、发布商品、上架、查询 SKU、扣减、回补的演示。
7. 在测试 MySQL 商品库查询刚创建的数据，确认写入的是该测试库。

只在 Nacos 中看到服务名，还需要继续确认健康检查、HTTP 访问和数据库读写。这些步骤需要在真实部署后完成。

## 8. 本次本机验证与参考

Product 原有测试和可执行 JAR 打包已通过。新增配置测试使用本地文件模拟远程配置导入，检查 test-lz 覆盖 H2 默认值、关闭初始化并保留正确的命名空间和分组，不会连接测试 MySQL。

尚未执行线上流水线，也未读写测试 MySQL。实际环境连通性和线上接口结果以第 7 节检查为准。

- [Spring Cloud Alibaba 2023 Nacos 配置导入说明](https://sca.aliyun.com/docs/2023/user-guide/nacos/advanced-guide/)
- [阿里云 Flow 流水线权限说明](https://help.aliyun.com/zh/yunxiao/user-guide/permission-management/)
