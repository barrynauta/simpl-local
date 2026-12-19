"""Small load measurement for QUALITY.md (Q1, Q2): N concurrent workers for D seconds, mixed GET traffic.

Usage: python3 tools/load.py <token> <seconds> <workers>
"""
import json
import statistics
import sys
import threading
import time
import urllib.request

TOKEN, SECONDS, WORKERS = sys.argv[1], float(sys.argv[2]), int(sys.argv[3])
TARGETS = {
    "list size 20": "http://localhost:8590/contract/v1/usageContracts?size=20",
    "list filtered": "http://localhost:8590/contract/v1/usageContracts?resourceName=load&size=20",
    "details": "http://localhost:8590/contract/v1/usageContracts/load-00042",
    "ui list": "http://localhost:8591/contract-ui/v1/contractOffers?size=20",
}
results = {k: [] for k in TARGETS}
errors = {k: 0 for k in TARGETS}
lock = threading.Lock()


def worker(i):
    names = list(TARGETS)
    end = time.time() + SECONDS
    n = i
    while time.time() < end:
        name = names[n % len(names)]
        n += 1
        req = urllib.request.Request(TARGETS[name], headers={"Authorization": "Bearer " + TOKEN})
        start = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=10) as r:
                r.read()
                ok = r.status < 500
        except urllib.error.HTTPError as e:
            ok = e.code < 500
        except Exception:
            ok = False
        took = (time.perf_counter() - start) * 1000
        with lock:
            results[name].append(took)
            if not ok:
                errors[name] += 1


threads = [threading.Thread(target=worker, args=(i,)) for i in range(WORKERS)]
t0 = time.time()
[t.start() for t in threads]
[t.join() for t in threads]
elapsed = time.time() - t0
total = sum(len(v) for v in results.values())
print(f"{total} requests in {elapsed:.1f} s = {total / elapsed:.1f} req/s, {WORKERS} workers")
for name, values in results.items():
    values.sort()
    p95 = values[int(len(values) * 0.95) - 1] if values else 0
    print(f"{name:14s} n={len(values):5d} p50={statistics.median(values):6.1f} ms p95={p95:6.1f} ms errors={errors[name]}")
