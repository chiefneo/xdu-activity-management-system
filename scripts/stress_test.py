import json
import threading
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone

BASE = "http://localhost:8080/api"
TZ = timezone(timedelta(hours=8))


def api_call(method, path, body=None, token=None):
    url = BASE + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8", errors="ignore")
        try:
            parsed = json.loads(raw)
        except Exception:
            parsed = {"code": -1, "message": raw}
        return err.code, parsed


def fmt_dt(dt):
    return dt.strftime("%Y-%m-%dT%H:%M:%S")


def main():
    now = datetime.now(TZ)
    # 1. 管理员登录获取 JWT
    st, res = api_call("POST", "/admin/auth/login", {"username": "admin", "password": "Admin@2026"})
    assert st == 200 and res["code"] == 0, f"登录失败: {res}"
    jwt = res["data"]["token"]
    print("[PASS] 管理员 JWT 登录成功")

    created_ids = []
    try:
        # ===== SP-01：50 线程同一时刻抢最后 1 个名额 =====
        st, act1 = api_call("POST", "/admin/activities", {
            "name": "SP01-并发抢最后名额压测",
            "type": "LECTURE",
            "intro": "自动化高并发测试活动",
            "registrationStart": fmt_dt(now - timedelta(hours=1)),
            "registrationDeadline": fmt_dt(now + timedelta(hours=2)),
            "startTime": fmt_dt(now + timedelta(hours=3)),
            "endTime": fmt_dt(now + timedelta(hours=5)),
            "location": "压测虚拟会场",
            "capacity": 1,
            "liveUrl": None
        }, token=jwt)
        assert st == 200, f"创建活动失败: {act1}"
        act1_id = act1["data"]["id"]
        created_ids.append(act1_id)

        _, pos1 = api_call("POST", f"/admin/activities/{act1_id}/posters", {}, token=jwt)
        code1 = pos1["data"]["publicCode"]

        n_threads = 50
        barrier = threading.Barrier(n_threads)

        def race_register(idx):
            phone = f"138{idx:08d}"
            barrier.wait()
            return api_call("POST", f"/public/posters/{code1}/registrations", {
                "name": f"压测用户{idx}",
                "phone": phone,
                "collegeId": 3
            })

        with ThreadPoolExecutor(max_workers=n_threads) as pool:
            results = list(pool.map(race_register, range(1, n_threads + 1)))

        ok_cnt = sum(1 for s, r in results if s == 200 and r["code"] == 0)
        full_cnt = sum(1 for s, r in results if r.get("code") == 40902)
        _, reg_list = api_call("GET", f"/admin/activities/{act1_id}/registrations", token=jwt)
        db_cnt = len(reg_list["data"])
        assert ok_cnt == 1 and full_cnt == 49 and db_cnt == 1, \
            f"SP-01 失败: ok={ok_cnt}, full={full_cnt}, db={db_cnt}"
        print(f"[PASS] SP-01 50线程抢最后1名额：成功={ok_cnt}，40902满额拒绝={full_cnt}，库内实存={db_cnt}（零超卖）")

        # ===== SP-02：20 线程同手机号并发提交 =====
        st, act2 = api_call("POST", "/admin/activities", {
            "name": "SP02-同号并发与防作弊签到压测",
            "type": "RECRUIT",
            "intro": "自动化同号去重与防作弊签到测试",
            "registrationStart": fmt_dt(now - timedelta(hours=1)),
            "registrationDeadline": fmt_dt(now + timedelta(hours=2)),
            "startTime": fmt_dt(now + timedelta(hours=2)),
            "endTime": fmt_dt(now + timedelta(hours=5)),
            "location": "压测虚拟会场",
            "capacity": 50,
            "liveUrl": None
        }, token=jwt)
        act2_id = act2["data"]["id"]
        created_ids.append(act2_id)
        _, pos2 = api_call("POST", f"/admin/activities/{act2_id}/posters", {}, token=jwt)
        code2 = pos2["data"]["publicCode"]

        dup_threads = 20
        barrier2 = threading.Barrier(dup_threads)

        def dup_register(idx):
            barrier2.wait()
            return api_call("POST", f"/public/posters/{code2}/registrations", {
                "name": "李明轩",
                "phone": "13900001111",
                "collegeId": 3
            })

        with ThreadPoolExecutor(max_workers=dup_threads) as pool:
            dup_results = list(pool.map(dup_register, range(dup_threads)))

        dup_ok = sum(1 for s, r in dup_results if s == 200 and r["code"] == 0)
        dup_rej = sum(1 for s, r in dup_results if r.get("code") == 40901)
        assert dup_ok == 1 and dup_rej == 19, f"SP-02 失败: ok={dup_ok}, dup={dup_rej}"
        print(f"[PASS] SP-02 20线程同号并发：成功={dup_ok}，40901重复拦截={dup_rej}")

        # ===== SP-06 / SP-07 / SP-08：防作弊签到专项对抗 =====
        st, _ = api_call("PUT", f"/admin/activities/{act2_id}/checkin-policy", {
            "mode": "BOTH",
            "openTime": fmt_dt(now - timedelta(minutes=10)),
            "closeTime": fmt_dt(now + timedelta(hours=2)),
            "centerLat": 34.1235800,
            "centerLng": 108.8312400,
            "radiusM": 150,
            "maxAccuracyM": 80
        }, token=jwt)
        assert st == 200
        _, tok_res = api_call("POST", f"/admin/activities/{act2_id}/checkin-tokens", {}, token=jwt)
        valid_token = tok_res["data"]["token"]
        fresh_iso = datetime.now(timezone.utc).isoformat()

        # 1) 错误/跨活动令牌 -> 42201
        _, r1 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": "tk_invalid_or_other_activity",
            "latitude": 34.1236000, "longitude": 108.8312500, "accuracyM": 15.0, "capturedAt": fresh_iso
        })
        assert r1["code"] == 42201, f"令牌拦截失败: {r1}"
        print("[PASS] SP-06 无效/跨活动动态令牌拦截（42201）")

        # 2) 越界距离（约 1111 米 > 150 米）-> 42202
        _, r2 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": valid_token,
            "latitude": 34.1335800, "longitude": 108.8312400, "accuracyM": 15.0, "capturedAt": fresh_iso
        })
        assert r2["code"] == 42202, f"距离越界拦截失败: {r2}"
        print(f"[PASS] SP-07 定位越界拦截（42202）：{r2['message']}")

        # 3) 精度超限（120m > 80m）-> 42202
        _, r3 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": valid_token,
            "latitude": 34.1236000, "longitude": 108.8312500, "accuracyM": 120.0, "capturedAt": fresh_iso
        })
        assert r3["code"] == 42202, f"精度拦截失败: {r3}"
        print(f"[PASS] SP-07 定位精度不足拦截（42202）：{r3['message']}")

        # 4) 伪造 5 分钟前过时定位时间 -> 42202
        stale_iso = (datetime.now(timezone.utc) - timedelta(minutes=5)).isoformat()
        _, r4 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": valid_token,
            "latitude": 34.1236000, "longitude": 108.8312500, "accuracyM": 15.0, "capturedAt": stale_iso
        })
        assert r4["code"] == 42202, f"过时定位拦截失败: {r4}"
        print(f"[PASS] SP-08 伪造过时采集时间拦截（42202）：{r4['message']}")

        # 5) 围栏内 + 有效动态码 -> 200 成功
        _, r5 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": valid_token,
            "latitude": 34.1237000, "longitude": 108.8313000, "accuracyM": 15.0, "capturedAt": fresh_iso
        })
        assert r5["code"] == 0, f"正常组合签到失败: {r5}"
        print(f"[PASS] 正常 BOTH 组合签到通过（距会场 {r5['data']['distanceM']} 米）")

        # 6) 重复签到 -> 40903
        _, r6 = api_call("POST", f"/public/activities/{act2_id}/checkins", {
            "phone": "13900001111", "token": valid_token,
            "latitude": 34.1237000, "longitude": 108.8313000, "accuracyM": 15.0, "capturedAt": fresh_iso
        })
        assert r6["code"] == 40903, f"重复签到拦截失败: {r6}"
        print("[PASS] 重复签到拦截（40903）")

        print("\n=== 全部高并发与防作弊专项压测 100% 通过！ ===")
    finally:
        # 自动软删除压测临时活动，保持后台列表整洁
        for aid in created_ids:
            api_call("DELETE", f"/admin/activities/{aid}", token=jwt)
        print(f"已自动清理 {len(created_ids)} 个临时压测活动。")


if __name__ == "__main__":
    main()