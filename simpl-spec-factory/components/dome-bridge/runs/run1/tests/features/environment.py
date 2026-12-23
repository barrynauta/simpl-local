import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "lib"))
# Step modules import each other inside step functions (own, operations, then): keep their folder importable at run time.
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "steps"))

import config  # noqa: E402
import api  # noqa: E402
import fakes  # noqa: E402
import flows  # noqa: E402


class Scenario:
    """State of one scenario."""

    def __init__(self, context):
        self.started = time.time()
        self.number = context.world.counter
        self.names = {}            # svc-1 -> unique aiServiceId
        self.actor = None          # None: by path. "anonymous": no token
        self.r = None              # last response of a When
        self.mark = context.world.dome.journal.mark() if context.world.dome else 0
        self.base_version = None   # onboarding version the story calls N
        self.declared_version = None
        self.deactivating = False  # apply before the request
        self.secrets = set()
        self.holds = {}
        self.cleanups = []
        self.data = {}

    def sid(self, name):
        if name not in self.names:
            self.names[name] = f"{name}-{flows.RUN}-{self.number}"
        return self.names[name]


def before_all(context):
    context.world = flows.World()
    # Counters live on the world: behave drops what a scenario hook sets on context after the scenario.
    context.world.counter = 0
    context.world.circuit_failures = 0
    context.store_down = "store_down" in str(context.config.userdata.get("mode", ""))
    ui = context.config.userdata.get("mode") == "ui"  # no fakes: no UI scenario can run in this build
    if context.config.dry_run or context.store_down or ui:
        return
    w = context.world
    w.dome, w.schemas = fakes.FakeDome(), fakes.FakeSchemaManager()
    flows.DOME = w.dome
    fakes.serve(w.dome, config.FAKE_DOME_PORT)
    fakes.serve(w.schemas, config.FAKE_SCHEMA_PORT)
    w.wm_dome = fakes.WireMock(config.DOME_STUB_URL, config.FAKE_DOME_PORT)
    w.wm_schemas = fakes.WireMock(config.SCHEMA_STUB_URL, config.FAKE_SCHEMA_PORT)
    w.wm_dome.install()
    w.wm_schemas.install()
    check_proxy(w)


def check_proxy(w):
    import requests
    mark = w.dome.journal.mark()
    r = requests.get(f"{config.DOME_STUB_URL}/tmf-api/productCatalogManagement/v4/productOffering", timeout=15)
    if not w.dome.journal.since(mark):
        raise RuntimeError(
            f"The WireMock stub cannot reach the suite's fake DOME ({r.status_code} {r.text[:300]}). "
            "Set FAKE_HOST and FAKE_BIND (see README.md).")


def heal_circuit(context):
    """Failures of an earlier scenario must not leave the circuit open."""
    if not context.world.circuit_failures:
        return
    if context.world.circuit_failures >= 5:
        time.sleep(config.CIRCUIT_OPEN + 1)
    flows.enable_discovery()
    good = 0
    for _ in range(30):
        r = api.call("POST", "/searches", user="qma", body={"text": "heal"})
        good = good + 1 if r.status == 200 else 0
        if good >= 10:
            break
        if r.status == 503:
            time.sleep(config.CIRCUIT_OPEN + 1)
    context.world.circuit_failures = 0


def before_scenario(context, scenario):
    context.world.counter += 1
    w = context.world
    if context.config.dry_run or context.store_down:
        context.s = Scenario(context)
        return
    w.wm_dome.remove_fault()
    w.wm_dome.install()
    w.wm_schemas.install()
    w.dome.reset_scenario()
    w.schemas.reset_scenario()
    try:
        heal_circuit(context)
    except Exception as exc:  # the scenario itself will show what is wrong
        print(f"circuit heal failed: {exc}")
        context.world.circuit_failures = 0
    context.s = Scenario(context)


def after_scenario(context, scenario):
    w = context.world
    if context.config.dry_run or context.store_down:
        return
    s = context.s
    failures = 0
    for f in w.dome.faults:
        if f.op in ("search", "create", "change", "retire", "write", "lookup") and \
                (f.hang_after_store or (f.status or 0) >= 500 or f.delay >= 5):
            failures += f.used
    context.world.circuit_failures += failures + s.data.get("reset_calls", 0)
    w.wm_dome.remove_fault()
    w.dome.faults = []
    w.dome.refuse_all = False
    w.schemas.reset_scenario()
    for cleanup in reversed(s.cleanups):
        try:
            cleanup()
        except Exception as exc:
            print(f"cleanup failed: {exc}")
    for sid in s.names.values():
        try:
            flows.settle(sid)
        except Exception as exc:
            print(f"could not settle {sid}: {exc}")
    try:
        if s.data.get("touched_onboarding") and flows.state() == "DEACTIVATING":
            flows.wait_onboarding(("DEACTIVATED", "CONNECTED"))
    except Exception as exc:
        print(f"could not settle the onboarding: {exc}")


def after_all(context):
    w = context.world
    if w.wm_dome:
        w.wm_dome.remove()
        w.wm_schemas.remove()


def before_step(context, step):
    """Step functions read the running step (its name and type) through context.step."""
    context.step = step
