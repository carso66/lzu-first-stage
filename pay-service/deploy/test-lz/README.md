# test-lz 部署

pay-service 默认 profile 为 `test-lz`，端口 8083。Nacos 地址为
`nacos.lanzhou-test-mid.svc.cluster.local:8848`，namespace ID 为 `test`，Group 为
`DEFAULT_GROUP`。该 DNS 地址需要在测试集群网络内访问。

## 1. 部署 MySQL（Kubernetes）

在已配置测试集群的终端执行以下命令，`<namespace>` 替换为 pay-service 的部署 namespace。
先在本机创建受保护的 `mysql-secret.env` 文件（不要提交），填入：

```text
MYSQL_ROOT_PASSWORD=<数据库 root 密码>
MYSQL_PASSWORD=<pay_service 用户密码>
```

```bash
kubectl -n <namespace> create secret generic pay-mysql-secret --from-env-file=mysql-secret.env
kubectl -n <namespace> create configmap pay-mysql-init --from-file=01-schema.sql=pay-service/deploy/test-lz/mysql/01-schema.sql
kubectl -n <namespace> apply -f pay-service/deploy/test-lz/mysql.yml
kubectl -n <namespace> rollout status statefulset/pay-mysql --timeout=600s
```

清单使用集群默认 StorageClass 申请 10Gi 持久卷；没有默认 StorageClass 时，需在
`volumeClaimTemplates.spec` 配置实际的 `storageClassName`。MySQL 只在集群内暴露 3306。
初始化脚本只在空数据目录上运行，包含订单、明细、支付表及索引，没有 DROP 语句。
已有数据库需先核对表结构，不能将初始化脚本当作升级脚本重复执行。

如需在测试主机使用 Docker Compose，可改用：

```bash
# 预先通过环境变量或未提交的 .env 设置 PAY_DB_PASSWORD、MYSQL_ROOT_PASSWORD。
docker compose -f pay-service/deploy/test-lz/compose.yml up -d --wait
```

Compose 默认仅绑定 `127.0.0.1:3306`；应用在其他主机时，设置 `MYSQL_BIND_ADDRESS`
为可访问的测试网卡地址，并在 Nacos 中使用该主机的实际地址。

## 2. 发布 Nacos 配置

将 [nacos/pay-service.yml](nacos/pay-service.yml) 发布为 YAML 配置：

- namespace ID：`test`
- Group：`DEFAULT_GROUP`
- Data ID：`pay-service.yml`

发布前替换模板中的数据库密码和 JWT 密钥。数据库密码必须与 Secret 中的
`MYSQL_PASSWORD` 一致；JWT 密钥必须与测试环境 User 服务实际使用的密钥一致。
默认 JDBC 地址中的 `pay-mysql` 仅适用于应用和 MySQL 在同一 Kubernetes namespace；
跨 namespace 时改为 `pay-mysql.<namespace>.svc.cluster.local`。

可通过部署环境变量提供 `PAY_DB_URL`、`PAY_DB_USERNAME`、`PAY_DB_PASSWORD` 和
`APP_JWT_SECRET` 作为备用值；远程配置优先。Nacos 配置导入为必需项，即使使用环境变量，
仍需提前发布 `pay-service.yml`。启用 Nacos 鉴权时提供 `NACOS_USERNAME`、`NACOS_PASSWORD`。

## 3. 打包并启动应用

```bash
mvn -f user-service/pom.xml -pl user-service-client -am -DskipTests install
mvn -f product-service/pom.xml -pl product-service-client -am -DskipTests install
mvn -f pay-service/pom.xml clean package
java -jar pay-service/pay-service-server/target/pay-service-server-1.0.0-SNAPSHOT.jar
```

本地开发显式传入 `--spring.profiles.active=local`；原有 `mysql,nacos` 联调 profile
仍可显式启用。测试资源固定使用 local/H2 并禁用 Nacos。

配置统一通过 Spring Boot 的 application 系列文件加载，不再使用 bootstrap 文件或
spring-cloud-starter-bootstrap。application.yml 只保留公共配置；application-local.yml
提供本地 H2 和 JWT；application-test-lz.yml 集中定义测试 Nacos 的连接信息与必需的
pay-service.yml 导入。部署时建议显式设置 SPRING_PROFILES_ACTIVE=test-lz。

应用部署时保持 `USER_SERVICE_URL`、`PRODUCT_SERVICE_URL` 为空，通过 Nacos 发现上游服务；
确认上游也注册到相同 namespace 和 Group。容器 IP 默认自动识别，特殊网络下可显式设置
`NACOS_INSTANCE_IP`。测试环境禁止运行 classpath 中带 DROP 的 `schema.sql`，关闭 H2 控制台，
测试环境默认开启模拟支付回调，用于联调支付成功流程；需要关闭时设置 `PAYMENT_MOCK_CALLBACK_ENABLED=false`。

启动后检查 `/actuator/health` 和 Nacos 的 pay-service 实例，并验证订单与支付接口。
