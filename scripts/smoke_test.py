#!/usr/bin/env python3
"""真实登录态并发验证：50 个新用户抢 20 件库存，并检查 requestId 幂等。"""

from __future__ import annotations

import argparse
import json
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor, as_completed
from typing import Any


def call(
    method: str,
    url: str,
    body: dict[str, Any] | None = None,
    token: str | None = None,
    timeout: float = 10,
):
    data = None if body is None else json.dumps(body).encode("utf-8")
    headers = {"Content-Type": "application/json"} if data is not None else {}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    request = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.status, json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        raw = error.read().decode("utf-8", errors="replace")
        try:
            return error.code, json.loads(raw)
        except json.JSONDecodeError:
            return error.code, {"code": error.code, "message": raw}


def register(base_url: str, username: str) -> dict[str, Any]:
    status, response = call(
        "POST",
        f"{base_url}/api/auth/register",
        {"username": username, "password": "demo123456", "displayName": username},
    )
    if status != 200 or response.get("code") != 0:
        raise RuntimeError(f"注册测试用户失败: {status} {response}")
    return response["data"]


def submit(
    base_url: str, payload: dict[str, Any], session: dict[str, Any]
) -> tuple[int, dict[str, Any], dict[str, Any], dict[str, Any]]:
    status, response = call(
        "POST",
        f"{base_url}/api/seckill/orders",
        payload,
        token=session["token"],
    )
    return status, response, payload, session


def wait_until_terminal(
    base_url: str, request_id: str, token: str, timeout: float
) -> dict[str, Any]:
    deadline = time.monotonic() + timeout
    last: dict[str, Any] = {}
    while time.monotonic() < deadline:
        status, response = call(
            "GET",
            f"{base_url}/api/seckill/orders/{request_id}",
            token=token,
        )
        last = response
        state = (response.get("data") or {}).get("state")
        if status == 200 and state in {"ORDER_CREATED", "FAILED"}:
            return response["data"]
        time.sleep(0.2)
    raise TimeoutError(f"{request_id} 未在 {timeout}s 内完成，最后响应: {last}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8081")
    parser.add_argument("--sku-id", type=int, default=1002)
    parser.add_argument("--requests", type=int, default=50)
    parser.add_argument("--workers", type=int, default=20)
    parser.add_argument("--stock", type=int, default=None, help="可选，仅用于提示；实际库存从商品接口读取")
    parser.add_argument("--timeout", type=float, default=35)
    args = parser.parse_args()
    base_url = args.base_url.rstrip("/")

    product_status, product_response = call(
        "GET", f"{base_url}/api/seckill/products/{args.sku_id}"
    )
    if product_status != 200 or product_response.get("code") != 0:
        raise RuntimeError(f"读取商品库存失败: {product_status} {product_response}")
    actual_stock = product_response["data"]["remainingStock"]
    if args.stock is not None and args.stock != actual_stock:
        print(f"提示：命令行 stock={args.stock} 与当前实际库存 {actual_stock} 不一致，按实际库存执行。")

    run_id = uuid.uuid4().hex[:8]
    print(f"测试批次 run_id={run_id}")
    usernames = [f"smoke_{run_id}_{index:03d}" for index in range(args.requests)]
    print(f"正在注册 {args.requests} 个隔离测试用户…")
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        sessions = list(pool.map(lambda name: register(base_url, name), usernames))

    payloads = [
        {
            "requestId": f"smoke-{run_id}-{index:04d}",
            "skuId": args.sku_id,
            "quantity": 1,
        }
        for index in range(args.requests)
    ]

    results: list[tuple[int, dict[str, Any], dict[str, Any], dict[str, Any]]] = []
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = [
            pool.submit(submit, base_url, payload, session)
            for payload, session in zip(payloads, sessions)
        ]
        for future in as_completed(futures):
            results.append(future.result())

    accepted = [
        (response, payload, session)
        for status, response, payload, session in results
        if status == 200 and response.get("code") == 0
    ]
    sold_out = [
        response
        for status, response, _, _ in results
        if status == 409 and "SOLD_OUT" in str(response.get("message", ""))
    ]
    unexpected = [
        {"status": status, "response": response}
        for status, response, _, _ in results
        if not (status == 200 or (status == 409 and "SOLD_OUT" in str(response.get("message", ""))))
    ]
    expected_accepted = min(actual_stock, args.requests)

    print(f"并发请求: {args.requests}, 商品 SKU: {args.sku_id}, 当前库存: {actual_stock}")
    print(f"预扣成功: {len(accepted)}, 售罄拒绝: {len(sold_out)}, 其他响应: {len(unexpected)}")
    if unexpected:
        print("非预期响应:", json.dumps(unexpected[:3], ensure_ascii=False, indent=2))

    terminal = [
        wait_until_terminal(base_url, payload["requestId"], session["token"], args.timeout)
        for _, payload, session in accepted
    ]
    created = [item for item in terminal if item["state"] == "ORDER_CREATED"]
    failed = [item for item in terminal if item["state"] == "FAILED"]
    unique_orders = {item["orderNo"] for item in created}

    print(f"异步落单: {len(created)}, 补偿失败: {len(failed)}, 唯一订单号: {len(unique_orders)}")

    duplicate_ok = True
    if accepted:
        original_response, original_payload, original_session = accepted[0]
        original_order_no = original_response["data"]["orderNo"]
        with ThreadPoolExecutor(max_workers=10) as pool:
            duplicate_results = list(
                pool.map(
                    lambda _: submit(base_url, original_payload, original_session),
                    range(10),
                )
            )
        duplicate_ok = all(
            status == 200
            and response.get("code") == 0
            and response["data"]["orderNo"] == original_order_no
            for status, response, _, _ in duplicate_results
        )
        print(f"同一 requestId 重放 10 次均返回同一 orderNo={original_order_no}: {duplicate_ok}")

    valid = (
        len(accepted) == expected_accepted
        and len(sold_out) == args.requests - expected_accepted
        and not unexpected
        and len(created) == expected_accepted
        and not failed
        and len(unique_orders) == expected_accepted
        and duplicate_ok
    )
    if not valid:
        print("FAIL：结果不满足防超卖或幂等不变量。请确认测试前商品库存为初始值。")
        return 1
    print("PASS：登录鉴权、并发防超卖和请求幂等全部通过。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
