"""Configuration of the suite. Everything comes from environment variables so the
suite runs unchanged against any build of the onboarding component.

Defaults are the build profile values (input/build.yaml, decisions E1 and E5)."""
import os


def _env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = _env("API_URL", "http://localhost:8396").rstrip("/")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8397").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8393/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "onboarding-tests")
TOKEN_CLIENT_SECRET = _env("TOKEN_CLIENT_SECRET")
MAIL_API_URL = _env("MAIL_API_URL", "http://localhost:8395").rstrip("/")
STUBS_URL = _env("STUBS_URL", "http://localhost:8390").rstrip("/")
UI_URL = _env("UI_URL", "http://localhost:4633").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8399").rstrip("/")
EIDAS_OFF_API_URL = _env("EIDAS_OFF_API_URL", "http://localhost:8394").rstrip("/")
EIDAS_OFF_UI_URL = _env("EIDAS_OFF_UI_URL", "http://localhost:4634").rstrip("/")

# Test users of decision E1: password = user name + suffix.
PASSWORD_SUFFIX = _env("TEST_PASSWORD_SUFFIX", "-pw")

# Host the component reaches the validation stub on (decision D60).
VALIDATION_BASE = _env("VALIDATION_BASE", "https://localhost:8443/validation")

# Optional: Keycloak admin, used only to make throwaway users (DELETE /user and
# first-time role assignment). Scenarios that need one are skipped without it.
KEYCLOAK_ADMIN_USER = _env("KEYCLOAK_ADMIN_USER")
KEYCLOAK_ADMIN_PASSWORD = _env("KEYCLOAK_ADMIN_PASSWORD")
KEYCLOAK_URL = _env("KEYCLOAK_URL", TOKEN_URL.split("/realms/")[0])
KEYCLOAK_REALM = _env("KEYCLOAK_REALM", TOKEN_URL.split("/realms/")[1].split("/")[0] if "/realms/" in TOKEN_URL else "simpl")

# Optional: a shell command that prints the backend's stdout (business logs, D29).
# Only @wip log scenarios use it.
LOG_COMMAND = _env("LOG_COMMAND")

# Waiting for asynchronous work (evaluation, jobs with PT2S intervals, mail outbox).
ASYNC_TIMEOUT = float(_env("ASYNC_TIMEOUT", "40"))
HTTP_TIMEOUT = float(_env("HTTP_TIMEOUT", "60"))

# Length of one HOUR of expiration timeframe in the test stack (E6: PT1S).
EXPIRY_HOUR_SECONDS = float(_env("EXPIRY_HOUR_SECONDS", "1"))

USERS = ["applicant1", "applicant2", "newuser1", "newuser2", "notary1",
         "manager1", "both1", "other1", "eidas1"]
APPLICANT_LIKE = ["applicant1", "applicant2", "newuser1", "newuser2", "eidas1"]

# Participant type usage inside the suite (only four types exist, D33, and a
# template per type is unique, D21):
#   CONSUMER                 requests without rules (standard flows)
#   DATA_PROVIDER            requests with validation rules (evaluation)
#   INFRASTRUCTURE_PROVIDER  requests with an eIDAS document template
#   APPLICATION_PROVIDER     template lifecycle; no request is ever created for it
TYPE_PLAIN = "CONSUMER"
TYPE_RULES = "DATA_PROVIDER"
TYPE_EIDAS = "INFRASTRUCTURE_PROVIDER"
TYPE_LIFECYCLE = "APPLICATION_PROVIDER"

PROBLEM_PREFIX = "urn:problem-type:simpl:onboarding:"
