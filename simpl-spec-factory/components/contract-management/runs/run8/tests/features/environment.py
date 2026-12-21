import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "lib"))

import flows  # noqa: E402
import sf  # noqa: E402


def before_scenario(context, scenario):
    context.run_id = sf.new_id("run")
    context.k = None
    context.r = None
    context.broken = set()
    context.memo = {}


def after_scenario(context, scenario):
    """Put every stub back, whatever happened, and repair the circuit breaker windows."""
    broken = getattr(context, "broken", set())
    if not broken:
        return
    for stub in broken:
        try:
            sf.set_mode(stub, "OK")
        except Exception as error:  # noqa: BLE001
            print(f"cleanup: could not reset stub {stub}: {error}")
    try:
        flows.heal(broken)
    except Exception as error:  # noqa: BLE001
        print(f"cleanup: healing failed: {error}")
