"""使用本机独立 Nacos 和两个临时 H2 服务验证真实 Feign 链路，不复用 IDEA 进程。"""
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import time
from contextlib import contextmanager
from http.client import HTTPConnection


ROOT = Path(__file__).resolve().parents[2]
NACOS = 18848
USER = 18081
PRODUCT = 18082
ACCESS_LOG = ROOT / "user-service/user-service-server/target" / f"seller-access-{time.time_ns()}.log"


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def request(port, method, path, body=None, token=None, expected=200):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    conn = HTTPConnection("127.0.0.1", port, timeout=10)
    try:
        conn.request(method, path, json.dumps(body) if body is not None else None, headers)
        response = conn.getresponse()
        payload = json.loads(response.read())
    finally:
        conn.close()
    code = payload.get("code")
    expected_code = 0 if expected == 200 else expected
    check(response.status == expected and (port == NACOS or code == expected_code),
          f"{method} {path}: HTTP {response.status}, code={code}, expected HTTP {expected}")
    return payload if port == NACOS else payload.get("data")


def instances(service):
    result = request(NACOS, "GET", f"/nacos/v1/ns/instance/list?serviceName={service}&groupName=LZU_LOCAL")
    return result["hosts"]


@contextmanager
def service(name, port, profile, main):
    target = ROOT / name / (name + "-server") / "target"
    dependencies = (target / "local-nacos.cp").read_text(encoding="utf-8").strip()
    cp = str(target / "classes") + os.pathsep + dependencies
    java = Path(os.environ["JAVA_HOME"]) / "bin" / "java"
    # 不继承外部配置中心、数据库和固定 Feign 地址。故意保留一个不可用的旧直连地址。
    env = {k: v for k, v in os.environ.items()
           if not k.upper().startswith(("SPRING_", "APP_", "LOCAL_", "NACOS_", "USER_SERVICE_"))}
    env.update(LOCAL_NACOS_SERVER_ADDR=f"127.0.0.1:{NACOS}", LOCAL_NACOS_DISCOVERY_ENABLED="true",
               USER_SERVICE_URL="http://127.0.0.1:1")
    log = target / "nacos-smoke.log"
    # 仅记录临时用户服务的方法、路径和状态；不包含认证头、参数及正文。
    access_options = []
    if port == USER:
        access_options = [
            "--server.tomcat.accesslog.enabled=true", "--server.tomcat.accesslog.buffered=false",
            "--server.tomcat.accesslog.rotate=false", "--server.tomcat.accesslog.pattern=%m %U %s",
            f"--server.tomcat.accesslog.directory={ACCESS_LOG.parent}",
            f"--server.tomcat.accesslog.prefix={ACCESS_LOG.stem}", "--server.tomcat.accesslog.suffix=.log",
        ]
    with log.open("wb") as output:
        proc = subprocess.Popen(
            [str(java), "-Xmx384m", "-cp", cp, main, f"--spring.profiles.active={profile}",
             "--server.address=127.0.0.1", f"--server.port={port}",
             "--spring.datasource.url=jdbc:h2:mem:w2_smoke;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
             *access_options],
            cwd=target, env=env, stdout=output, stderr=subprocess.STDOUT,
            creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        try:
            for _ in range(120):
                check(proc.poll() is None, f"{name} 启动失败，见 {log}")
                hosts = instances(name)
                if len(hosts) == 1 and hosts[0]["healthy"] and hosts[0]["enabled"]:
                    host = hosts[0]
                    check((host["ip"], host["port"]) == ("127.0.0.1", port), f"{name} 实例不符合预期")
                    print(f"LZU_LOCAL / {name} -> 127.0.0.1:{port} healthy", flush=True)
                    break
                time.sleep(1)
            else:
                raise RuntimeError(f"{name} 注册超时，见 {log}")
            yield
        finally:
            if proc.poll() is None:
                proc.terminate()
                try:
                    proc.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    proc.kill()
                    proc.wait()


def verify():
    password = secrets.token_hex(8)
    account = {"account": "w2seller", "password": password}
    # 先创建买家，确保卖家账号编号和档案编号不相同。
    request(USER, "POST", "/api/buyers/register",
            {"account": "w2buyer", "password": password, "name": "买家", "phone": "13800000001"})
    seller = request(USER, "POST", "/api/sellers/register",
                     dict(account, name="卖家", shopName="联调店", phone="13800000002"))
    token = request(USER, "POST", "/api/accounts/login", account)["token"]
    identity = request(USER, "GET", "/internal/sellers/current", token=token)
    check(identity["accountId"] == seller["accountId"] and identity["sellerId"] == seller["sellerId"]
          and identity["accountId"] != identity["sellerId"], "卖家身份不匹配")
    status_path = f"/api/sellers/{identity['sellerId']}/status"
    category = request(PRODUCT, "POST", "/api/categories", {"name": "联调类目"}, token)
    data = {"name": "联调商品", "categoryId": category["id"], "skus": [{"price": 1200, "stock": 3}]}
    item = request(PRODUCT, "POST", "/api/products", data, token)
    path = f"/api/products/{item['id']}"
    check(item["status"] == "DRAFT", "发布应为草稿")
    request(PRODUCT, "PUT", path + "/on", token=token)
    check(request(PRODUCT, "GET", path, token=token)["status"] == "ON", "上架未生效")
    print("发布 DRAFT -> ON，账号与卖家编号不同，验证通过", flush=True)

    request(USER, "PUT", status_path, {"status": 0}, token)
    request(PRODUCT, "POST", "/api/products", data, token, 403)
    request(PRODUCT, "PUT", path + "/off", token=token, expected=403)
    check(request(PRODUCT, "GET", path, token=token)["status"] == "ON", "被拒绝的下架修改了状态")
    request(USER, "PUT", status_path, {"status": 1}, token)
    request(PRODUCT, "PUT", path + "/off", token=token)
    check(request(PRODUCT, "GET", path, token=token)["status"] == "OFF", "恢复后下架未生效")
    print("同一 Token：禁用后发布和下架均 403，恢复后下架成功", flush=True)
    # 第一次是脚本直接查询；其余五次必须来自商品端，防止只做本地判断也能通过。
    statuses = [line.split()[-1] for line in ACCESS_LOG.read_text().splitlines()
                if line.startswith("GET /internal/sellers/current ")]
    check(statuses == ["200", "200", "200", "403", "403", "200"], f"用户端请求记录异常: {statuses}")
    print("用户端确认 5 次 Feign 请求，HTTP 状态：" + ", ".join(statuses[1:]), flush=True)
    return data, token


if __name__ == "__main__":
    for port in (USER, PRODUCT):
        with socket.socket() as probe:
            probe.bind(("127.0.0.1", port))
    for name in ("product-service", "user-service"):
        check(not instances(name), f"{name} 已存在，请使用独立的本地 Nacos")
    with service("product-service", PRODUCT, "nacos", "com.xingyun.training.product.server.ProductServiceApplication"):
        with service("user-service", USER, "local", "com.xingyun.training.user.server.UserServiceApplication"):
            data, token = verify()
        request(PRODUCT, "POST", "/api/products", data, token, 503)
        page = request(PRODUCT, "GET", "/api/products/page", token=token)
        check(page["total"] == 1, "失败的发布不应新增商品")
        print("停止临时用户服务后发布返回 503，商品总数仍为 1。联调通过。")
