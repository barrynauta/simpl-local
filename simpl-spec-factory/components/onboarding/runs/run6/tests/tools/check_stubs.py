"""Validates every canned stub answer against the neighbour's published contract, without a running stack.
Usage: python3 tools/check_stubs.py (exit 0 when all answers are valid)."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lib"))

from onbtest import stubs  # noqa: E402

CHECKS = [
    ("IdP ParticipantDetailResponse", lambda: stubs.participant_answer(stubs.DEFAULT_PARTICIPANT_ID)),
    ("SAP IdentityAttributePagedResponse", stubs.identity_attribute_catalogue),
    ("IdP Problem 409", lambda: stubs.problem(409, "Conflict", "conflict")),
    ("IdP Problem 400", lambda: stubs.problem(400, "Bad request", "badRequest")),
    ("Validator ValidationErrorResponse", stubs.validator_rejection),
    ("Validator ProblemDetail 500", lambda: stubs.validator_problem(500)),
    ("Validator ProblemDetail 502", lambda: stubs.validator_problem(502)),
    ("Validator ProblemDetail 400", lambda: stubs.validate(
        "validator", "ProblemDetail", {"type": "/error/bad-request", "title": "Bad request", "status": 400})),
]


def main():
    failed = 0
    for name, fn in CHECKS:
        try:
            fn()
            print(f"ok    {name}")
        except AssertionError as e:
            failed += 1
            print(f"FAIL  {name}: {e}")
    codes = [i.get("code") for i in stubs.identity_attribute_catalogue().get("items", [])]
    print("catalogue codes:", codes)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
