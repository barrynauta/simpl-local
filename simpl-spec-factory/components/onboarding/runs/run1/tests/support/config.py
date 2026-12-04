"""Configuration, only from environment variables (build profile `tests.environment`)."""
import os
import re
from urllib.parse import urlparse


def _env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = _env("API_URL", "http://localhost:8396").rstrip("/")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8397").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8393/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "onboarding-tests")
MAIL_API_URL = _env("MAIL_API_URL", "http://localhost:8395").rstrip("/")
STUBS_URL = _env("STUBS_URL", "http://localhost:8390").rstrip("/")
UI_URL = _env("UI_URL", "http://localhost:4633").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8399").rstrip("/")
# Management port of the store-down backend; not in the build profile, so optional.
STORE_DOWN_MANAGEMENT_URL = _env("STORE_DOWN_MANAGEMENT_URL")

# Password of a test user: decision E1 says user name + '-pw'. PASSWORD_<USER> overrides.
PASSWORD_SUFFIX = _env("PASSWORD_SUFFIX", "-pw")

# Keycloak admin access, only used to create a throwaway user for DELETE /user (D13).
KEYCLOAK_ADMIN_USER = _env("KEYCLOAK_ADMIN_USER", "admin")
KEYCLOAK_ADMIN_PASSWORD = _env("KEYCLOAK_ADMIN_PASSWORD", "admin")

# Identity attribute codes; read from the Security Attributes Provider stub when not set.
IDENTITY_ATTRIBUTE_CODES = [c.strip() for c in _env("IDENTITY_ATTRIBUTE_CODES", "").split(",") if c.strip()]

# Base of validationUri for content check rules (D22). Host must be on the allow list
# (E6: 'localhost'). The path under it is answered by WireMock (/validation/...).
VALIDATION_URI_BASE = _env("VALIDATION_URI_BASE", "https://localhost/validation").rstrip("/")

# Business log source (D29: tests read the container's stdout).
BUSINESS_LOG_COMMAND = _env(
    "BUSINESS_LOG_COMMAND",
    "docker compose -p ob-factory-run1 logs --no-color --no-log-prefix --since 30m",
)

# Timing (build profile: expiry hour length PT1S, job intervals PT2S).
EVALUATION_WAIT_SECONDS = float(_env("EVALUATION_WAIT_SECONDS", "45"))
JOB_WAIT_SECONDS = float(_env("JOB_WAIT_SECONDS", "40"))
ACCOUNT_DELETION_WAIT_SECONDS = float(_env("ACCOUNT_DELETION_WAIT_SECONDS", "90"))
MAIL_WAIT_SECONDS = float(_env("MAIL_WAIT_SECONDS", "30"))
HTTP_TIMEOUT_SECONDS = float(_env("HTTP_TIMEOUT_SECONDS", "60"))

# Participant types: two kept for request scenarios, two kept free for template CRUD.
MANAGED_TYPES = ["CONSUMER", "DATA_PROVIDER"]
FREE_TYPES = ["APPLICATION_PROVIDER", "INFRASTRUCTURE_PROVIDER"]

# Prefix of every organisation name the suite creates, so leftovers can be found.
ORG_PREFIX = "bt-"


def password_for(user):
    return _env("PASSWORD_" + re.sub(r"[^A-Za-z0-9]", "_", user).upper(), user + PASSWORD_SUFFIX)


def keycloak_base_and_realm():
    """Derive http(s)://host:port and the realm from TOKEN_URL."""
    parsed = urlparse(TOKEN_URL)
    match = re.search(r"/realms/([^/]+)/", parsed.path)
    realm = match.group(1) if match else "simpl"
    prefix = parsed.path[: match.start()] if match else ""
    return f"{parsed.scheme}://{parsed.netloc}{prefix}", realm
