import json
from urllib.parse import urlparse, parse_qs


def P(ctx, pn="P"):
    return ctx.pcs[pn]


def calls(ctx, pn, svc, writes_only=False):
    k = "a" if svc == "agents" else "s"
    since = ctx.marks.get(k)
    if since is None:
        since = getattr(ctx, "marks0", {}).get(k)
    return P(ctx, pn).calls(svc, since=since, writes_only=writes_only)


def jbody(c):
    try:
        return json.loads(c.get("body") or "{}")
    except Exception:
        return {}


def idp_events(ctx, pn):
    """Normalised Identity Provider calls of P in time order: (kind, detail, call)."""
    p = P(ctx, pn)
    names = {c.id: c.name for c in p.creds}
    out = []
    for c in calls(ctx, pn, "idp"):
        url, m = c["url"], c["method"].upper()
        path = url.split("?")[0]
        if m == "PUT" and path.endswith("/status"):
            out.append(("PUT_STATUS", jbody(c).get("status"), c))
        elif m == "PATCH":
            cid = path.rsplit("/", 1)[-1]
            out.append(("PATCH", (names.get(cid, cid), jbody(c).get("status")), c))
        elif m == "GET" and path.endswith("/credentials"):
            q = parse_qs(urlparse(url).query)
            out.append(("LIST", (q.get("status", [None])[0], int(q.get("page", ["0"])[0]), q.get("pageSize", [None])[0]), c))
        elif m == "GET" and "/credentials/" in path:
            out.append(("READ_CRED", names.get(path.rsplit("/", 1)[-1]), c))
        elif m == "GET" and path.endswith("/status"):
            out.append(("GET_STATUS", None, c))
        elif m == "GET":
            out.append(("GET_PARTICIPANT", None, c))
        else:
            out.append((m, path, c))
    return out


