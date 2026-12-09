"""The calls the Offboarding service sent to the stubs, per participant (decision D103).

Requests are attributed by participant id (paths), by the participant's own credential ids and Tier 1 user
ids, and by the participant's agent hosts; only requests logged after the scenario's journal mark count.
"""
import re

from . import config as C
from .wiremock import body_json, header, path_of, query_of


class Event:
    def __init__(self, kind, req, detail=None):
        self.kind = kind          # READ_P, READ_STATUS, PUT_STATUS, LIST, GET_CRED, PATCH, CATALOGUE, ...
        self.req = req
        self.detail = detail or {}
        self.t = int(req.get("loggedDate") or 0)

    def __repr__(self):
        d = ",".join(f"{k}={v}" for k, v in self.detail.items())
        return f"{self.kind}({d})@{self.t}"

    @property
    def method(self):
        return self.req.get("method")

    def header(self, name):
        return header(self.req, name)


def _alt(values):
    return "(" + "|".join(re.escape(v) for v in values) + ")"


def stub_requests(ctx, p, since):
    stubs = ctx.stubs
    reqs = stubs.find({"method": "ANY", "urlPathPattern": f".*{re.escape(p.pid)}.*"})
    if p.creds:
        ids = [c.cid for c in p.creds]
        for i in range(0, len(ids), 40):
            reqs += stubs.find({"method": "ANY",
                                "urlPathPattern": re.escape(C.IDP_BASE) + "/credentials/" + _alt(ids[i:i + 40])})
    uids = [u.uid for u in p.users] + [u.uid for u in getattr(p, "other_users", [])]
    if uids:
        reqs += stubs.find({"method": "ANY", "urlPathPattern": re.escape(C.USERSROLES_BASE) + ".*/users/" + _alt(uids)})
    seen, out = set(), []
    for r in reqs:
        rid = r.get("id") or (r.get("url"), r.get("loggedDate"), r.get("method"))
        if rid in seen:
            continue
        seen.add(rid)
        if int(r.get("loggedDate") or 0) > since:
            out.append(r)
    return out


def agent_requests(ctx, p, since, hosts=None):
    out = []
    for a in p.agents:
        if hosts is not None and a.host not in hosts:
            continue
        reqs = ctx.agents.find({"method": "ANY", "urlPathPattern": ".*",
                                "headers": {"Host": {"matches": re.escape(a.host) + "(:[0-9]+)?"}}})
        for r in reqs:
            if int(r.get("loggedDate") or 0) > since:
                r = dict(r, _alias=a.alias, _host=a.host)
                out.append(r)
    return out


def classify(p, r):
    path = path_of(r)
    m = r.get("method")
    pid = p.pid
    if "_alias" in r:
        return Event("AGENT", r, {"agent": r["_alias"]})
    if re.search(re.escape(C.CATALOGUE_BASE) + r"(/v1)?/participants/" + pid + "/activeResourceDescriptionSummary$", path):
        return Event("CATALOGUE", r)
    if re.search(re.escape(C.ONBOARDING_BASE) + r"(/v1)?/participants/" + pid + "/tier1Users$", path):
        return Event("ONBOARDING", r)
    mm = re.search(r"/users/([0-9a-fA-F-]{36})$", path)
    if mm and path.startswith(C.USERSROLES_BASE):
        uid = mm.group(1)
        name = next((u.name for u in list(p.users) + list(getattr(p, "other_users", [])) if u.uid == uid), uid)
        return Event({"GET": "UR_GET", "PUT": "UR_PUT", "DELETE": "UR_DELETE"}.get(m, "UR_" + m), r,
                     {"user": name, "body": body_json(r)})
    if path.startswith(C.USERSROLES_BASE):
        return Event("UR_OTHER", r)
    ppath = f"{C.IDP_BASE}/participants/{pid}"
    if path == ppath and m == "GET":
        return Event("READ_P", r)
    if path == f"{ppath}/status":
        if m == "GET":
            return Event("READ_STATUS", r)
        b = body_json(r) or {}
        return Event("PUT_STATUS", r, {"status": b.get("status")})
    if path == f"{ppath}/credentials" and m == "GET":
        q = query_of(r)
        st = (q.get("status") or [None])[0]
        page = (q.get("page") or ["0"])[0]
        size = (q.get("pageSize") or [None])[0]
        return Event("LIST", r, {"status": st, "page": page, "pageSize": size})
    mm = re.search(re.escape(C.IDP_BASE) + r"/credentials/([^/?]+)$", path)
    if mm:
        c = p.cred_by_id(mm.group(1))
        name = c.name if c else mm.group(1)
        if m == "GET":
            return Event("GET_CRED", r, {"cred": name})
        b = body_json(r) or {}
        return Event("PATCH" if m == "PATCH" else "CRED_" + m, r,
                     {"cred": name, "status": b.get("status"), "reason": b.get("reason")})
    return Event("OTHER", r, {"path": path, "method": m})


def events(ctx, p, since=None, with_agents=True):
    since = ctx.marks["stubs"] if since is None else since
    evs = [classify(p, r) for r in stub_requests(ctx, p, since)]
    if with_agents:
        amark = ctx.marks["agents"] if since == ctx.marks["stubs"] else since
        evs += [classify(p, r) for r in agent_requests(ctx, p, amark)]
    evs.sort(key=lambda e: e.t)
    return evs


def describe(evs):
    return ", ".join(repr(e) for e in evs) or "<no calls>"
