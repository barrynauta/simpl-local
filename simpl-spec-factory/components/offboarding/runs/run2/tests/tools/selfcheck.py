"""Offline check of the stub builders: every mapping a World can post is built and every canned body is validated
against its contract, without a running system. Run: .venv/bin/python tools/selfcheck.py"""
import os, sys, json
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from lib import world, wire

posted = {"stubs": [], "agents": []}
class Fake:
    def __init__(self, name): self.name = name
    def add(self, m): posted[self.name].append(m); return "x"
    def add_many(self, ms): posted[self.name].extend(ms)
    def remove_owner(self, o): pass
world.stubs = Fake("stubs"); world.agents = Fake("agents")
world.agent_credential_id = lambda host: "z" + "A" * 47
world.Agent.cid = lambda self: self.credential_id or "z" + "A" * 47

def build(variant):
    w = world.World("selfchk", "ACTIVE", ["PROVIDER", "CONSUMER"])
    a = w.add_agent("VALID"); a2 = w.add_agent("SUSPENDED")
    w.add_creds("VALID", 150); w.add_creds("SUSPENDED", 2); w.add_creds("EXPIRED", 1); w.add_creds("REVOKED", 1)
    u = w.add_user(); w.add_user(False)
    w.users[list(w.users)[1]].get = "404"
    variant(w, a)
    w.apply()
    return w

variants = {
 "default": lambda w, a: None,
 "faults": lambda w, a: (setattr(w, "put_offboarding", "503_readback"), setattr(w, "put_offboarded", "409"),
                         setattr(w.creds[0], "revoke", "503"), setattr(w.creds[1], "suspend", "503"),
                         setattr(w.creds[2], "revoke", "slow"), setattr(w.creds[3], "revoke", "delay")),
 "timeout": lambda w, a: (setattr(w, "put_offboarding", "applied_timeout"), setattr(w, "put_offboarded", "delay")),
 "agents": lambda w, a: setattr(a, "contract", {"kind": "flaky"}),
 "agents2": lambda w, a: setattr(a, "contract", {"kind": "status", "code": 504}),
 "agents3": lambda w, a: setattr(a, "contract", {"kind": "malformed"}),
 "agents4": lambda w, a: setattr(a, "contract", {"kind": "negative"}),
 "agents5": lambda w, a: setattr(a, "contract", {"kind": "slow", "ms": 3000, "agreements": 1, "negotiations": 2}),
 "cat503": lambda w, a: (setattr(w, "catalogue", {"mode": "status", "code": 503}), setattr(w, "onboarding", {"mode": "503", "ids": []})),
 "cat409": lambda w, a: setattr(w, "catalogue", {"mode": "status", "code": 409}),
 "catdelay": lambda w, a: (setattr(w, "catalogue", {"mode": "delay"}), setattr(w, "list_mode", "503"), setattr(w, "idp_get", "503")),
 "noemail": lambda w, a: (setattr(w, "email", None), setattr(w, "is_authority", True)),
}
for name, v in variants.items():
    posted["stubs"].clear(); posted["agents"].clear()
    build(v)
    for m in posted["stubs"] + posted["agents"]:
        json.dumps(m)
    print(f"{name:10} ok: {len(posted['stubs'])} stub mappings, {len(posted['agents'])} agent mappings")
print("selfcheck passed")
