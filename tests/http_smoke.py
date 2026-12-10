"""Smoke HTTP externo com segredo efemero e dados ficticios.

Uso, depois de compilar para out:
  JAVA_BIN=java CLASSPATH=out python3 tests/http_smoke.py
"""
import json
import os
import secrets
import socket
import subprocess
import time
import urllib.error
import urllib.request
import uuid

JAVA = os.environ.get("JAVA_BIN", "java")
CP = os.environ.get("CLASSPATH", "out")
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))
passed = 0


def check(condition, name):
    global passed
    if not condition:
        raise AssertionError(name)
    passed += 1
    print("OK", name)


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def request(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers=headers or {})
    try:
        with OPENER.open(req, timeout=5) as r:
            return r.status, r.read().decode(), r.headers
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode(), e.headers


def wait_health(port):
    for _ in range(50):
        try:
            if request(f"http://127.0.0.1:{port}/health")[0] == 200:
                return
        except Exception:
            time.sleep(0.1)
    raise AssertionError("health nao respondeu")


def main():
    secret = secrets.token_urlsafe(48)
    env = {k: v for k, v in os.environ.items() if "proxy" not in k.lower()}
    port = free_port()
    env.update({
        "JAVATITAN_JWT_SECRET": secret,
        "JAVATITAN_PORT": str(port),
        "JAVATITAN_SECURE_MODE": "false",
        "JAVATITAN_JWT_PLAN": "PRO",
    })
    token = subprocess.check_output(
        [JAVA, "-cp", CP, "com.javatitan.engine.TokenGenerator"], env=env, text=True
    ).strip()
    server = subprocess.Popen(
        [JAVA, "-Duser.language=pt", "-Duser.country=BR", "-cp", CP,
         "com.javatitan.engine.MotorFinanceiro"],
        env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    )
    try:
        wait_health(port)
        check(True, "producao health")
        payload = json.dumps({
            "idCliente": str(uuid.uuid4()), "valorBruto": 1000.00, "plano": "PRO"
        }).encode()
        status, body, headers = request(
            f"http://127.0.0.1:{port}/api/calcular", payload,
            {"Content-Type": "application/json", "Authorization": "Bearer " + token,
             "X-Request-Id": "invalido com espaco"},
        )
        check(status == 200 and '"valorLiquido":850.00' in body, "producao calculo JSON pt-BR")
        rid = headers.get("X-Request-Id", "")
        check(0 < len(rid) <= 64 and " " not in rid, "request id saneado")
        check(request(f"http://127.0.0.1:{port}/api/calcular", payload,
                      {"Content-Type": "application/json"})[0] == 401, "sem JWT 401")
        check(request(f"http://127.0.0.1:{port}/metrics")[0] == 200, "metrics local")
    finally:
        server.terminate()
        server.wait(timeout=5)

    demo_port = free_port()
    demo_env = dict(env, PORT=str(demo_port))
    demo = subprocess.Popen(
        [JAVA, "-cp", CP, "com.javatitan.engine.DemoServer"],
        env=demo_env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    )
    try:
        wait_health(demo_port)
        status, page, _ = request(f"http://127.0.0.1:{demo_port}/")
        check(status == 200 and "a partir de R$ 7.997" in page
              and "https://wa.me/5512996262600" in page, "demo pagina")
        status, body, _ = request(
            f"http://127.0.0.1:{demo_port}/api/demo/calcular",
            b'{"valorBruto":1000.00,"plano":"PRO"}',
            {"Content-Type": "application/json"},
        )
        check(status == 200 and '"valorLiquido":850.00' in body, "demo calculo")
        status, _, _ = request(
            f"http://127.0.0.1:{demo_port}/api/demo/calcular",
            b'{"valorBruto":1000001,"plano":"PRO"}',
            {"Content-Type": "application/json"},
        )
        check(status == 400, "demo limite")
    finally:
        demo.terminate()
        demo.wait(timeout=5)
    print(f"{passed}/{passed} testes HTTP passaram")


if __name__ == "__main__":
    main()
