"""Checks every stub fixture under fixtures/stubs against the neighbour contracts (fixtures/contracts).
Run: .venv/bin/python tools/check_stubs.py"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "features"))
from lib import contracts  # noqa: E402

checked = contracts.check_all_fixtures()
print("stub fixtures match the contracts:", ", ".join(checked))
