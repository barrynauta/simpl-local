"""Configuration from environment variables only (build profile, tests.environment).

Every value has the default of the build profile, so the suite runs unchanged against any
implementation that follows the profile; override any of them in the environment.
"""
import os


def _env(name, default):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


GATEWAY_URL = _env("GATEWAY_URL", "http://localhost:8396").rstrip("/")
APPLICANT_API_URL = _env("APPLICANT_API_URL", GATEWAY_URL + "/onboardingApplicantApi").rstrip("/")
MANAGEMENT_API_URL = _env("MANAGEMENT_API_URL", GATEWAY_URL + "/onboardingManagementApi").rstrip("/")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8397").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", GATEWAY_URL + "/auth/realms/authority/protocol/openid-connect/token")
APPLICANT_TOKEN_URL = _env("APPLICANT_TOKEN_URL", GATEWAY_URL + "/auth/realms/onboarding/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "onboarding-tests")
PASSWORD_SUFFIX = _env("USER_PASSWORD_SUFFIX", "-Pass1!")
MAIL_API_URL = _env("MAIL_API_URL", "http://localhost:8395").rstrip("/")
STUBS_URL = _env("STUBS_URL", "http://localhost:8390").rstrip("/")
# How the backend reaches WireMock inside the compose network (validationUri of content check rules).
STUBS_INTERNAL_URL = _env("STUBS_INTERNAL_URL", "http://stubs:8080").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8399").rstrip("/")
EIDAS_OFF_API_URL = _env("EIDAS_OFF_API_URL", "http://localhost:8394").rstrip("/")
LOGS_CMD = _env("LOGS_CMD", "docker compose -p ob-factory-run5 logs --no-log-prefix backend")
KEYCLOAK_ADMIN_URL = _env("KEYCLOAK_ADMIN_URL", "http://localhost:8393").rstrip("/")
KEYCLOAK_ADMIN_USER = _env("KEYCLOAK_ADMIN_USER", "admin")
KEYCLOAK_ADMIN_PASSWORD = _env("KEYCLOAK_ADMIN_PASSWORD", "admin")

# Waiting times in seconds. Jobs (expiry, account deletion) run on the test interval override of the
# build profile (timing, E6); evaluations call stubs that answer at once unless a scenario delays them.
EVAL_WAIT = float(_env("EVAL_WAIT_SECONDS", "60"))
JOB_WAIT = float(_env("JOB_WAIT_SECONDS", "150"))
MAIL_WAIT = float(_env("MAIL_WAIT_SECONDS", "45"))
LOG_WAIT = float(_env("LOG_WAIT_SECONDS", "20"))
HTTP_TIMEOUT = float(_env("HTTP_TIMEOUT_SECONDS", "40"))

# Users of the build profile (setup-realm.py). Applicants live in realm 'onboarding' and call the
# applicant prefix; management users live in realm 'authority' and call the management prefix.
APPLICANT_USERS = ("applicant1", "applicant2", "newuser1", "newuser2", "eidas1")
MANAGEMENT_USERS = ("notary1", "manager1", "both1", "other1")
ANONYMOUS = ("anonymous", "nobody", "no-token")
EMAIL_DOMAIN = "example.org"


def is_applicant(user):
    return user in APPLICANT_USERS


def base_for(user):
    """API base for a user: the gateway prefix of the user's realm (build profile lessons_from_run3)."""
    return APPLICANT_API_URL if is_applicant(user) else MANAGEMENT_API_URL


def token_url_for(user):
    return APPLICANT_TOKEN_URL if is_applicant(user) else TOKEN_URL


def email_of(user):
    return f"{user}@{EMAIL_DOMAIN}"
