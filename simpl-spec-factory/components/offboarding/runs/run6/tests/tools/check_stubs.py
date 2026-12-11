"""Offline check: build every stub mapping group for sample participants and validate each canned answer against
the neighbour's schema (contracts.stub_check runs inside the builders). Needs no running system."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from support import model, util  # noqa: E402

model.fixture_cred_id = lambda host: "zFixture" + host.replace(".", "")[:30]
p = model.Participant("P")
p.roles = ["PROVIDER", "CONSUMER"]
a = p.add_agent("a")
b = p.add_agent("b", cm={"status": 500})
p.set_creds([("a", "VALID", "a"), ("c2", "VALID", "a"), ("c3", "SUSPENDED", "a"), ("b", "VALID", "b")])
p.catalogue = {"active": 0}
u = p.users.append(model.User("U1")) or p.users[0]
p.users.append(model.User("U2"))
p.users[1].missing = True
for grp, (wm, fn) in p._builders().items():
    ms = fn()
    print("%-10s %5d mappings" % (grp, len(ms)))
for agent in p.agents:
    model.agent_mappings(agent.host, {"agreements": 1, "negotiations": 2})
    model.agent_mappings(agent.host, {"first_timeout": True, "agreements": 0, "negotiations": 0})
p.catalogue = {"status": 409}
p.build_catalogue()
print("contract validation: ok")
