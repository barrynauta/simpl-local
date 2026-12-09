"""Configuration of the suite: environment variables only (build profile, tests.environment)."""
import os


def env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


GATEWAY_URL = env("GATEWAY_URL", "http://localhost:8396")
APPLICANT_API_URL = env("APPLICANT_API_URL", GATEWAY_URL + "/onboardingApplicantApi")
MANAGEMENT_API_URL = env("MANAGEMENT_API_URL", env("API_URL", GATEWAY_URL + "/onboardingManagementApi"))
MANAGEMENT_URL = env("MANAGEMENT_URL", "http://localhost:8397")
TOKEN_URL = env("TOKEN_URL", GATEWAY_URL + "/auth/realms/authority/protocol/openid-connect/token")
APPLICANT_TOKEN_URL = env("APPLICANT_TOKEN_URL", GATEWAY_URL + "/auth/realms/onboarding/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "onboarding-tests")
PASSWORD_SUFFIX = env("PASSWORD_SUFFIX", "-Pass1!")
MAIL_API_URL = env("MAIL_API_URL", "http://localhost:8395")
STUBS_URL = env("STUBS_URL", "http://localhost:8390")
# How the backend containers reach WireMock (validationUri of content check rules points there).
STUBS_INTERNAL_URL = env("STUBS_INTERNAL_URL", "http://stubs:8080")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8399")
EIDAS_OFF_API_URL = env("EIDAS_OFF_API_URL", "http://localhost:8394")
UI_URL = env("UI_URL", "http://localhost:4633")
EIDAS_OFF_UI_URL = env("EIDAS_OFF_UI_URL", "http://localhost:4634")
LOGS_CMD = env("LOGS_CMD", "docker compose -p ob-factory-run4 logs --no-log-prefix backend")

# Users per realm (setup-realm.py). Applicants use the applicant prefix and realm 'onboarding',
# management users use the management prefix and realm 'authority'.
APPLICANT_USERS = env("APPLICANT_USERS", "applicant1,applicant2,newuser1,newuser2,eidas1").split(",")
MANAGEMENT_USERS = env("MANAGEMENT_USERS", "notary1,manager1,both1,other1").split(",")
USER_EMAIL_DOMAIN = env("USER_EMAIL_DOMAIN", "example.org")

# Optional: identity attribute codes known to the Security Attributes Provider stub (comma separated).
# When empty the suite reads them from the WireMock mappings.
VALID_IDENTITY_ATTRIBUTE_CODES = [c for c in env("VALID_IDENTITY_ATTRIBUTE_CODES", "").split(",") if c]

HTTP_TIMEOUT = float(env("HTTP_TIMEOUT_SECONDS", "30"))
EVAL_WAIT = float(env("EVAL_WAIT_SECONDS", "90"))
EXPIRY_WAIT = float(env("EXPIRY_WAIT_SECONDS", "180"))
MAIL_WAIT = float(env("MAIL_WAIT_SECONDS", "60"))
LOG_WAIT = float(env("LOG_WAIT_SECONDS", "30"))
# Delay of the 'slow' validator stub answers, to keep a request observable in EVALUATING (below the 10 s read timeout of D22).
SLOW_VALIDATOR_MS = int(env("SLOW_VALIDATOR_MS", "6000"))

# Participant types: CONSUMER carries the request flows, APPLICATION_PROVIDER is a scratch template that the
# template and rule scenarios delete and create again (no request is ever created for it).
FLOW_TYPE = env("FLOW_PARTICIPANT_TYPE", "CONSUMER")
SCRATCH_TYPE = env("SCRATCH_PARTICIPANT_TYPE", "APPLICATION_PROVIDER")
