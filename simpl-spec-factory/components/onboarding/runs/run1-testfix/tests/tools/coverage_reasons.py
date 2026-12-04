"""Reasons for live criteria, decisions and quality targets without a runnable
scenario. Used by tools/gen_ui_features.py and tools/gen_coverage.py."""

_D2 = "Retired by D2: not a source for this build"
_D3 = "Retired by D2 and D3: registration is the Keycloak page, not built by this component"

# Story keys or single criteria that no scenario covers on purpose.
RETIRED = {
    "SIMPL-1152": _D2 + " (replaced by SIMPL-7929 and SIMPL-8228)",
    "SIMPL-6275": _D2 + " (replaced by SIMPL-10821; AC2 and AC4 carry over through D9 and D10, tested there)",
    "SIMPL-6619": _D2 + " (replaced by SIMPL-32181)",
    "SIMPL-6620": _D2 + " (replaced by SIMPL-32181)",
    "SIMPL-2815": _D3,
    "SIMPL-3910": _D3,
    "SIMPL-15909": _D3,
    "SIMPL-18603": _D3,
    "SIMPL-5123": _D2 + " (public creation not built; replaced by SIMPL-21602, SIMPL-22686, SIMPL-23307)",
    "SIMPL-1148": _D2 + " (replaced by SIMPL-8228; no paging on identity attributes)",
    "SIMPL-18671": _D2 + " (participant management, out of scope)",
    "SIMPL-20636": _D2 + " (prefill API deprecated by SIMPL-24271; GET /user/onboardingData answers 404 per D26, tested in 00)",
    "SIMPL-256/AC2": _D2 + " (the register button of SIMPL-256 is replaced by SIMPL-23304)",
    "SIMPL-5236/AC2": _D2 + " (replaced by SIMPL-22405, SIMPL-31514, SIMPL-31515)",
    "SIMPL-5236/AC3": _D2 + " (replaced by SIMPL-22405, SIMPL-31514, SIMPL-31515)",
    "SIMPL-21602/AC5": _D2 + " (deprecated by SIMPL-22677)",
    "SIMPL-22686/AC3": _D2 + " (deprecated by SIMPL-22677)",
    "SIMPL-4637/AC2": "Dropped by D18: credential download belongs to the Identity Provider; the onboarding UI shows no credential link",
    "SIMPL-21602/AC1": "Deprecated by SIMPL-22924/AC1 (D1 rule 2); the newer criterion is tested",
    "SIMPL-21602/AC2": "Deprecated by SIMPL-22924/AC1 (D1 rule 2); the newer criterion is tested",
    "SIMPL-21602/AC3": "Deprecated by SIMPL-22924/AC2 (D1 rule 2); the newer criterion is tested",
    "SIMPL-21602/AC4": "Deprecated by SIMPL-22924/AC3 (D1 rule 2); the newer criterion is tested",
    "SIMPL-21608/AC1": "Deprecated by SIMPL-22684/AC1 (D1 rule 2)",
    "SIMPL-21608/AC2": "Deprecated by SIMPL-22684/AC1 (D1 rule 2)",
    "SIMPL-21608/AC6": "Deprecated by SIMPL-24271/AC1 (D1 rule 2)",
}
for n in range(1, 8):
    RETIRED[f"SIMPL-5691/AC{n}"] = _D2 + " (copy of generic CRUD; timeframe rules tested through SIMPL-9745 and SIMPL-22405, D12)"
for n in range(1, 6):
    RETIRED[f"SIMPL-5693/AC{n}"] = _D2 + " (copy of generic CRUD; timeframe rules tested through SIMPL-22405, D12)"

# Live criteria with a scenario that cannot run against the API (tagged @wip),
# or with no scenario, and why.
NOT_RUNNABLE = {
    "SIMPL-10115/AC1": "@wip: the retention period stays P30D in the build profile, so the retention job never selects a request during a run",
    "SIMPL-10115/AC2": "@wip: as AC1 (retention period P30D)",
    "SIMPL-10115/AC3": "No scenario: preventing concurrent job runs in a cluster needs two replicas; the build runs one",
    "SIMPL-10115/AC4": "No scenario: forcing a job failure needs control of the database, which tests may not touch (E3)",
    "SIMPL-24269/AC1": "@wip: depends on the retention job (P30D)",
    "SIMPL-24269/AC2": "@wip: depends on the retention job (P30D)",
    "SIMPL-12206/AC1": "@wip: the stuck-job interval is observable only through a stuck evaluation, see AC2",
    "SIMPL-12206/AC2": "@wip: the evaluation timeout stays PT15M in the build profile",
    "SIMPL-12206/AC3": "No scenario: a technical job failure cannot be caused from outside without touching the store",
    "SIMPL-6248/AC4": "No scenario: concurrent job runs need two replicas; the build runs one",
    "SIMPL-6248/AC5": "No scenario: forcing a job failure needs control of the database",
    "SIMPL-20251/AC7": "No scenario: deployment documentation is not reachable through the API (checked by the reviewer)",
    "SIMPL-20519/AC6": "No scenario: deployment documentation is not reachable through the API",
    "SIMPL-20637/AC5": "No scenario: deployment documentation is not reachable through the API",
    "SIMPL-20251/AC6": "@wip: eIDAS is enabled in the build profile; the disabled case (403 featureDisabled) needs another deployment",
    "SIMPL-20519/AC4": "@wip: eIDAS is enabled in the build profile; the disabled case needs another deployment",
    "SIMPL-20637/AC4": "@wip: eIDAS is enabled in the build profile; the disabled case needs another deployment",
    "SIMPL-32181/AC1": "Covered indirectly: the business log line format is checked (D29); the use of the common logging library is a code property",
    "SIMPL-32181/AC2": "No scenario: whether an event table is read is not observable through the API",
    "SIMPL-5190/AC9": "No scenario: an unexpected internal error cannot be caused from outside; the D4 problem shape for 5xx is checked through the store-down suite",
    "SIMPL-19832/AC2": "Out of scope by D20: on an automatic approval the e-mail goes to the applicant (tested as SIMPL-19833/AC2); D20 sends the NOTARY e-mail only on a move to IN_REVIEW",
    "SIMPL-23296/AC3": "No scenario: an internal error of GET /user cannot be caused from outside; D4 problem shape for 5xx is checked through the store-down suite",
}

# Decisions with no scenario of their own, and why.
DECISION_REASONS = {
    "D1": "Source hierarchy: applied while writing every scenario, no behaviour of its own",
    "D2": "Retired sources: listed in COVERAGE.md as reasons, no behaviour of its own",
    "D3": "Registration is the Keycloak page, outside this component; only UI scenarios touch it",
    "D19": "Monetisation is not built: nothing to observe except absence, which the contract checks (D36) cover",
    "D32": "Naming only",
    "D35": "No decidedBy field: checked as absence in the request detail scenario",
    "E2": "No gateway in the build: the suite calls the component directly, which every scenario does",
    "E3": "Store choice: tests never read the database",
    "E4": "No broker: nothing to observe",
    "E5": "Ports: the suite takes the URLs from the build profile through environment variables",
    "E7": "Library choices: not observable through the API",
}

Q_REASONS = {
    "Q4": "Availability, backup and restore are checked in step 70 (dump, drop, restore); not black-box API behaviour",
    "Q5": "Design load: the load test runs the Q2 mix with 50 users; scaling to two replicas needs a second deployment",
    "Q6": "Maintainability (coverage, mutation score, complexity) is a property of the code, not of the API",
}

# Decided points with no scenario of their own, and why (suite review SR-28).
GAP_REASONS = {
    "D12: uploads and comments do not restart the expiry clock":
        "Not tested: with an hour of 1 s and a job interval of 2 s, telling 'expired on time' from 'expired after a restarted clock' needs a margin below the job jitter; the scenario would be flaky",
    "D26: a validly signed token with the wrong audience or issuer, and a client-credentials token":
        "Not tested: E1 gives the tests only the public password-grant client 'onboarding-tests'; minting a realm-signed token with another audience or a client-credentials token needs a confidential client the decisions do not provide. Forged, unsigned, foreign-key and expired tokens are tested (00_conventions)",
    "D11: a slot of a type without a signature check accepts any bytes; a real PNG is accepted":
        "Not tested: the standard template has only PDF slots and the signature check for PDF is tested both ways; a PNG or other-type slot would need a further template variant on the shared CONSUMER template",
    "D17: the next approval reuses the participant through the reference after a failed compensation":
        "Not tested: needs the attribute assignment and the participant deletion to fail in the same approval and then a second approval; the compensation itself is tested (15_dependencies)",
    "D14: a failed APPLICANT role assignment removes the saved request and answers 503":
        "Not tested: the role assignment is a Keycloak admin call (E1), which the tests cannot make fail without stopping Keycloak for every other scenario",
}


# --------------------------------------------------------------------------- UI (step 60)

# UI criteria that the browser suite cannot automate. Tagged @manual by
# tools/gen_ui_features.py; listed with the reason in COVERAGE.md. "Question:" names the
# decision that is missing.
UI_MANUAL = {
    "SIMPL-20250/AC9": "Reads the deployment documentation, not the UI. Check by review of the build's README.",
    "SIMPL-20516/AC5": "Reads the deployment documentation, not the UI. Check by review of the build's README.",
    "SIMPL-20250/AC8": "Needs the eIDAS feature switched off; the stack runs one configuration (E6: "
                       "ONBOARDING_EIDAS_ENABLED=true). Question: a second UI deployment or a test switch for it.",
    "SIMPL-20516/AC4": "Needs the eIDAS feature switched off; the stack runs one configuration (E6: "
                       "ONBOARDING_EIDAS_ENABLED=true). Question: a second UI deployment or a test switch for it.",
    "SIMPL-22684/AC5": "Needs Keycloak terms and conditions switched on with custom labels; that is realm "
                       "configuration outside the build (D3), not set in the test realm (E1).",
    "SIMPL-21608/AC3": "Conflicts with the newer SIMPL-23302/AC1 and D14 (first name, last name and e-mail come "
                       "from the token and are not asked). Question: retire SIMPL-21608/AC3.",
    "SIMPL-21608/AC5": "Conflicts with D15 (an applicant may hold several requests) and the newer SIMPL-22676/AC2 "
                       "(a button to create a new request). Question: retire SIMPL-21608/AC5.",
    "SIMPL-24271/AC1": "Only retires SIMPL-21608/AC6; no behaviour to observe.",
    "SIMPL-24286/AC1": "Needs a store without any template. The tests may not reset the store (build profile) and "
                       "existing requests block template deletion (D21).",
    "SIMPL-24286/AC3": "D14 overrides it: the body carries participantType.value and the template is not sent. "
                       "Question: confirm D14 and retire the criterion.",
    "SIMPL-4649/AC4": "D10 keeps the status unchanged when a document is requested; no decision names the UI text "
                      "that shows 'additional documents requested'. Question: the indicator text.",
    "SIMPL-24262/AC1": "D5 and D36 refuse to delete a rule still used by a request (409 resourceInUse); the criterion "
                       "deletes it. Question: owner answer to SR-05 (suite review).",
}

# UI scenarios whose criterion speaks for another user than the generator's guess.
UI_USERS = {
    "SIMPL-255/AC3": "notary1",      # governance authority user without T2IAAM
    "SIMPL-259/AC1": "a visitor",    # no account yet
    "SIMPL-259/AC2": "a visitor",
    "SIMPL-260/AC1": "applicant1",   # a user of an applicant participant
    "SIMPL-260/AC2": "applicant1",
    "SIMPL-260/AC3": "applicant1",
    "SIMPL-264/AC2": "applicant1",   # 'my onboarding request'
    "SIMPL-266/AC2": "applicant1",
    "SIMPL-13257/AC1": "applicant1",
    "SIMPL-13257/AC2": "applicant1",
    "SIMPL-4650/AC1": "applicant1",
    "SIMPL-4650/AC2": "applicant1",
    "SIMPL-4650/AC5": "applicant1",
    "SIMPL-4690/AC5": "applicant1",
    "SIMPL-4699/AC2": "applicant1",
    "SIMPL-31018/AC1": "applicant1",  # 'logged in with the APPLICANT role'
    "SIMPL-31018/AC2": "applicant1",
    "SIMPL-31018/AC3": "applicant1",
    "SIMPL-31018/AC4": "applicant1",
    "SIMPL-31018/AC5": "applicant1",
    "SIMPL-31308/AC1": "applicant1",
    "SIMPL-31308/AC2": "applicant1",
    "SIMPL-31476/AC1": "applicant1",
    "SIMPL-22676/AC1": "newuser2",    # 'I have not created onboarding requests in the past'
    "SIMPL-23304/AC4": "newuser2",
    "SIMPL-20243/AC2": "eidas1",      # 'logged in via eIDAS'
    "SIMPL-20243/AC3": "eidas1",
    "SIMPL-20243/AC4": "eidas1",
    "SIMPL-20243/AC6": "eidas1",
    "SIMPL-20243/AC7": "eidas1",
    "SIMPL-21608/AC4": "eidas1",
    "SIMPL-21599/AC1": "notary1",
}
