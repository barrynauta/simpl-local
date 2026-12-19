"""Small fuzzer: sends malformed requests to every operation of the OpenAPI files and reports any 5xx answer.

Usage: python3 tools/fuzz.py   (stack running, .env in the working directory)
"""
import json
import random
import sys
import urllib.error
import urllib.parse
import urllib.request

import yaml

random.seed(7)
ENV = dict(line.strip().split("=", 1) for line in open(".env") if "=" in line and not line.startswith("#"))


def token():
    data = urllib.parse.urlencode({"grant_type": "password", "client_id": "contract-manager-ui",
                                   "username": "cm-writer", "password": ENV["CM_USER_PASSWORD"]}).encode()
    with urllib.request.urlopen("http://localhost:8593/realms/simpl/protocol/openid-connect/token", data) as r:
        return json.load(r)["access_token"]


VALUES = [None, 0, -1, 1e308, True, "", " ", "x" * 5000, "\u0000", "<script>", "%00", "../../etc", "did:web:a.b",
          "ACCEPTED", "2026-13-45T99:00:00Z", [], {}, [1, "a"], {"a": {"b": [None]}}, "ﬀ\ud83d\ude00", "' OR 1=1 --"]
PATH_VALUES = ["x", "a%20b", "0", "x" * 300, "%2e%2e", "did:web:x", "00000000-0000-0000-0000-000000000000"]


def body_for(schema_props):
    body = {}
    for name in schema_props:
        body[name] = random.choice(VALUES)
    if random.random() < 0.3:
        body["unknown"] = 1
    return body


def send(method, url, headers, data):
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            return r.status
    except urllib.error.HTTPError as e:
        return e.code
    except Exception as e:  # noqa: BLE001
        return f"error {e}"


def main():
    jwt = token()
    services = [("http://localhost:8590", "backend/contract-manager/src/main/resources/api/openapi.yaml"),
                ("http://localhost:8591", "backend/contract-ui/src/main/resources/api/openapi.yaml")]
    keys = [ENV.get("CM_API_KEY_CONNECTOR"), ENV.get("CM_API_KEY_UI_BACKEND"), ENV.get("CM_API_KEY_MONITORING"),
            ENV.get("UI_API_KEY")]
    total, bad = 0, []
    for base, spec_file in services:
        spec = yaml.safe_load(open(spec_file))
        prefix = spec["servers"][0]["url"] if spec.get("servers") else ""
        prefix = urllib.parse.urlsplit(prefix).path
        for path, ops in spec["paths"].items():
            for method, op in ops.items():
                if method not in ("get", "post", "put", "patch", "delete"):
                    continue
                props = {}
                rb = (op.get("requestBody") or {}).get("content", {}).get("application/json", {})
                schema = rb.get("schema", {})
                if "$ref" in schema:
                    name = schema["$ref"].split("/")[-1]
                    schema = spec["components"]["schemas"][name]
                props = schema.get("properties", {})
                for i in range(25):
                    concrete = path
                    for seg in [s for s in path.split("/") if s.startswith("{")]:
                        concrete = concrete.replace(seg, random.choice(PATH_VALUES), 1)
                    headers = {"Content-Type": random.choice(["application/json", "application/json", "text/plain"]),
                               "Accept": random.choice(["application/json", "*/*", "application/problem+json"])}
                    if random.random() < 0.5:
                        headers["Authorization"] = "Bearer " + jwt
                    else:
                        headers["X-Api-Key"] = random.choice(keys) or "x"
                    data = json.dumps(body_for(props)).encode() if method in ("post", "put", "patch") else None
                    if data is not None and random.random() < 0.1:
                        data = b"{\"a\":"
                    query = "?" + urllib.parse.urlencode({"page": random.choice(["-1", "x", "0"]),
                                                          "size": random.choice(["0", "1000", "5"])})
                    status = send(method.upper(), base + prefix + concrete + (query if method == "get" else ""),
                                  headers, data)
                    total += 1
                    if not isinstance(status, int) or status >= 500:
                        bad.append((method.upper(), prefix + concrete, status))
    print(f"requests {total}, 5xx or transport errors {len(bad)}")
    for b in bad[:20]:
        print("  ", *b)
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
