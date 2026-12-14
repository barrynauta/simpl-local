"""Configuration of the Onboarding API suite. Everything comes from environment variables.

Defaults are the values of the build profile (input/build.yaml, tests.environment). The suite runs
unchanged against any implementation that is reachable under these addresses.
"""
import os


def _env(name, default):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


def _int(name, default):
    return int(_env(name, str(default)))


GATEWAY_URL = _env("GATEWAY_URL", "http://localhost:8396").rstrip("/")
APPLICANT_API_URL = _env("APPLICANT_API_URL", GATEWAY_URL + "/onboardingApplicantApi").rstrip("/")
MANAGEMENT_API_URL = _env("MANAGEMENT_API_URL", _env("API_URL", GATEWAY_URL + "/onboardingManagementApi")).rstrip("/")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8397").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", GATEWAY_URL + "/auth/realms/authority/protocol/openid-connect/token")
APPLICANT_TOKEN_URL = _env("APPLICANT_TOKEN_URL", GATEWAY_URL + "/auth/realms/onboarding/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "onboarding-tests")
PASSWORD_SUFFIX = _env("PASSWORD_SUFFIX", "-Pass1!")
MAIL_API_URL = _env("MAIL_API_URL", "http://localhost:8395").rstrip("/")
STUBS_URL = _env("STUBS_URL", "http://localhost:8390").rstrip("/")
# How the backend container reaches the stub server (validationUri of content check rules, D22).
STUBS_INTERNAL_URL = _env("STUBS_INTERNAL_URL", "http://stubs:8080").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8399").rstrip("/")
EIDAS_OFF_API_URL = _env("EIDAS_OFF_API_URL", "http://localhost:8394").rstrip("/")
LOGS_CMD = _env("LOGS_CMD", "docker compose -p ob-factory-run6 logs --no-log-prefix backend")
# Keycloak admin API, used only to create and remove throw-away applicant accounts (DELETE /user, D13).
KEYCLOAK_ADMIN_URL = _env("KEYCLOAK_ADMIN_URL", "http://localhost:8393").rstrip("/")
KEYCLOAK_ADMIN_USER = _env("KEYCLOAK_ADMIN_USER", "admin")
KEYCLOAK_ADMIN_PASSWORD = _env("KEYCLOAK_ADMIN_PASSWORD", "admin")
APPLICANT_REALM = _env("APPLICANT_REALM", "onboarding")

# Users of the applicant realm (onboarding); every other user is a management user (realm authority).
APPLICANT_USERS = set(_env("APPLICANT_USERS", "applicant1,applicant2,newuser1,newuser2,eidas1").split(","))
NOTARY_EMAILS = [e for e in _env("NOTARY_EMAILS", "notary1@example.org,both1@example.org").split(",") if e]

# Waits, in seconds. The build profile gives a test-only interval override for expiry and jobs but no
# value, so the waits are generous and can be tuned without touching the suite.
HTTP_TIMEOUT = _int("HTTP_TIMEOUT", 30)
EVALUATION_WAIT = _int("EVALUATION_WAIT", 45)
EXPIRY_WAIT = _int("EXPIRY_WAIT", 150)
ACCOUNT_DELETION_WAIT = _int("ACCOUNT_DELETION_WAIT", 120)
MAIL_WAIT = _int("MAIL_WAIT", 40)
LOG_WAIT = _int("LOG_WAIT", 20)
JOURNAL_WAIT = 2.0  # lesson of Off-boarding run 6: calls can reach the journal after the answer

PARTICIPANT_TYPES = ["CONSUMER", "DATA_PROVIDER", "INFRASTRUCTURE_PROVIDER", "APPLICATION_PROVIDER"]
# Identity attribute codes the Security Attributes Provider stub knows (catalogue, D17).
IDENTITY_ATTRIBUTE_CODES = ["ONB-ATTR-1", "ONB-ATTR-2", "ONB-ATTR-3", "ONB-ATTR-4"]
SUITE_TAG = "onboarding-api-suite"

HERE = os.path.dirname(os.path.abspath(__file__))
WORK_DIR = os.path.abspath(os.path.join(HERE, "..", ".."))
FIXTURES = os.path.join(WORK_DIR, "fixtures")
STATE_DIR = os.path.join(WORK_DIR, ".state")

# experiments/upstream-run6: upstream checks codes against the real Security Attributes Provider.
if os.environ.get("SAP_IA_URL"):
    from . import upstream as _upstream
    IDENTITY_ATTRIBUTE_CODES = _upstream.identity_attribute_codes()[:4]
