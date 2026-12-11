"""Registry of the UI cases: one function per live UI criterion (story/ACn). The generic scenarios of
features/ui carry the criterion as data; the step 'the UI shows' runs the case of the scenario's AC tag.

Case modules: ui_cases_templates (T2IAA_M pages), ui_cases_requests (applicant and NOTARY pages)."""
CASES = {}


def case(key):
    def register(fn):
        CASES[key] = fn
        return fn
    return register


def load():
    from . import ui_cases_templates, ui_cases_requests  # noqa: F401  (registers the cases)
    return CASES
