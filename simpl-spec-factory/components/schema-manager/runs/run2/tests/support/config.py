"""All configuration comes from environment variables, so the suite runs unchanged
against any implementation of the Schema Manager. Defaults follow input/build.yaml."""
import os

_HERE = os.path.dirname(os.path.abspath(__file__))
WORK_DIR = os.path.dirname(_HERE)


def _env(name, default):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


# Base address of the API, including the base path /v1. Paths in the suite are written
# relative to it ("/schemas"), never with /v1 again.
API_URL = _env("API_URL", "http://localhost:8296/v1").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8299/v1").rstrip("/")

# Identity provider (password grant on a public test client, D39 and build.yaml).
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8293/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "schema-tests")
TOKEN_CLIENT_SECRET = _env("TOKEN_CLIENT_SECRET", "")
USER_PASSWORD = _env("USER_PASSWORD", "Password1!")
USERS = {
    "ga-admin": _env("USER_GA_ADMIN", "ga-admin"),
    "ga-viewer": _env("USER_GA_VIEWER", "ga-viewer"),
    "ga-norole": _env("USER_GA_NOROLE", "ga-norole"),
    "participant": _env("USER_PARTICIPANT", "participant"),
}
# Optional: a client whose access tokens live a few seconds, for the expiry scenario (@wip).
SHORT_TOKEN_CLIENT = _env("SHORT_TOKEN_CLIENT", "")
SHORT_TOKEN_LIFESPAN_SECONDS = int(_env("SHORT_TOKEN_LIFESPAN_SECONDS", "0"))

# Mail stub (Mailpit HTTP API, D41 and build.yaml).
MAIL_API_URL = _env("MAIL_API_URL", "http://localhost:8295/api/v1").rstrip("/")
MAIL_WAIT_SECONDS = float(_env("MAIL_WAIT_SECONDS", "20"))
MAIL_QUIET_SECONDS = float(_env("MAIL_QUIET_SECONDS", "6"))
# Optional comma-separated addresses of the stubbed participants (D41). When set, the
# recipients of Provider e-mails are checked against them.
PROVIDER_EMAILS = [a.strip().lower() for a in _env("PROVIDER_EMAILS", "").split(",") if a.strip()]
NON_PROVIDER_EMAILS = [a.strip().lower() for a in _env("NON_PROVIDER_EMAILS", "").split(",") if a.strip()]

# Webhook receiver run by the tests on the host (D43).
WEBHOOK_RECEIVER_PORT = int(_env("WEBHOOK_RECEIVER_PORT", "8298"))
WEBHOOK_RECEIVER_BIND = _env("WEBHOOK_RECEIVER_BIND", "0.0.0.0")
WEBHOOK_RECEIVER_URL_FROM_STACK = _env("WEBHOOK_RECEIVER_URL_FROM_STACK", "http://host.docker.internal:8298").rstrip("/")
RECEIVER_WAIT_SECONDS = float(_env("RECEIVER_WAIT_SECONDS", "5"))
RECEIVER_QUIET_SECONDS = float(_env("RECEIVER_QUIET_SECONDS", "2"))

# Semantic validation (D23, D42): base of the internal vocabulary namespaces. The default is
# the namespace of the OpenAPI example of localReferenceUnavailable.
INTERNAL_VOCABULARY_BASE = _env("INTERNAL_VOCABULARY_BASE", "https://authority.example/vocabulary-manager/content/")
# D23 leaves to the SDK which namespaces are internal; the build writes it in its INTERFACES.md (D42).
# Scenarios tagged @internal-vocabulary are skipped unless this is set explicitly.
INTERNAL_VOCABULARY_BASE_SET = bool(os.environ.get("INTERNAL_VOCABULARY_BASE"))

# Schema definition fixtures; a build may point this at its own known-valid samples.
SCHEMA_FIXTURES_DIR = _env("SCHEMA_FIXTURES_DIR", os.path.join(WORK_DIR, "fixtures"))

# Requests can take long: event delivery is synchronous (D24) with retries and a 30 s read timeout.
HTTP_TIMEOUT = float(_env("HTTP_TIMEOUT", "150"))
PAGE_SIZE_FOR_SCANS = int(_env("PAGE_SIZE_FOR_SCANS", "100"))

# User interface (build.yaml: ui port 4533; D38 names port 4200 for upstream). Step 60 browser steps.
UI_URL = _env("UI_URL", "http://localhost:4533").rstrip("/")
UI_TIMEOUT_MS = int(_env("UI_TIMEOUT_MS", "15000"))
UI_HEADLESS = _env("UI_HEADLESS", "1") not in ("0", "false", "no")
