"""Configuration, only through environment variables (defaults from input/build.yaml)."""
import os
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent


def env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = env("API_URL", "http://localhost:8296/v1").rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8299/v1").rstrip("/")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8293/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "schema-tests")
TOKEN_CLIENT_SECRET = env("TOKEN_CLIENT_SECRET")
USER_PASSWORD = env("USER_PASSWORD", "Password1!")
USERS = {
    "ga-admin": env("USER_ADMIN", "ga-admin"),
    "ga-viewer": env("USER_VIEWER", "ga-viewer"),
    "ga-norole": env("USER_NOROLE", "ga-norole"),
    "participant": env("USER_PARTICIPANT", "participant"),
}

# Provider e-mails (D25, D41). Default: Mailpit of the build profile. If APPRISE_JOURNAL_URL
# is set, the recorder of an Apprise stub is read instead (JSON list of {recipient,title,body}).
MAIL_API_URL = env("MAIL_API_URL", "http://localhost:8295/api/v1").rstrip("/")
APPRISE_JOURNAL_URL = env("APPRISE_JOURNAL_URL")
MAIL_WAIT_SECONDS = float(env("MAIL_WAIT_SECONDS", "20"))
MAIL_NEGATIVE_WAIT_SECONDS = float(env("MAIL_NEGATIVE_WAIT_SECONDS", "6"))

# Webhook receiver run by the tests on the host (D43).
WEBHOOK_RECEIVER_PORT = int(env("WEBHOOK_RECEIVER_PORT", "8298"))
WEBHOOK_RECEIVER_URL_FROM_STACK = env("WEBHOOK_RECEIVER_URL_FROM_STACK", "http://host.docker.internal:8298").rstrip("/")
EVENT_WAIT_SECONDS = float(env("EVENT_WAIT_SECONDS", "2"))

# Semantic validation (D23, D42): namespace base of internal vocabularies. Default from the
# OpenAPI example of localReferenceUnavailable. See COVERAGE.md, assumption A2.
# Which namespaces the SDK treats as internal is not specified (D23). Scenarios tagged
# @needs_internal_vocabulary run only when the build's value is given in this variable;
# otherwise they are skipped with "environment not configured" (SUITE-REVIEW SR-01).
INTERNAL_VOCABULARY_BASE_SET = env("INTERNAL_VOCABULARY_BASE") is not None
INTERNAL_VOCABULARY_BASE = env("INTERNAL_VOCABULARY_BASE", "https://authority.example/vocabulary-manager/content/")
# External namespace for the warning fixture. The warning code externalReferenceSkipped is
# asserted only when the build declares this namespace as external (D23, SR-04).
EXTERNAL_VOCABULARY_BASE_SET = env("EXTERNAL_VOCABULARY_BASE") is not None
EXTERNAL_VOCABULARY_BASE = env("EXTERNAL_VOCABULARY_BASE", "https://example.org/vocab/")

# Before the run, create one schema from resource-valid.ttl and stop the run when the build
# rejects it (fixture namespaces of D19 guessed, assumption A1). Set to 0 to skip.
FIXTURE_PRECHECK = env("FIXTURE_PRECHECK", "1") != "0"

# Expected recipients of Provider e-mails with the canned stubs (stubs/canned, D25, D41):
# Providers with a contact e-mail and an enabled provider attribute, and the participants
# that must get nothing (a Consumer and a Provider whose attribute is disabled).
PROVIDER_EMAILS = [x.strip().lower() for x in env("PROVIDER_EMAILS", "data.provider@example.org,app.provider@example.org").split(",") if x.strip()]
NON_PROVIDER_EMAILS = [x.strip().lower() for x in env("NON_PROVIDER_EMAILS", "consumer@example.org,disabled.provider@example.org").split(",") if x.strip()]

FIXTURES_DIR = pathlib.Path(env("FIXTURES_DIR", str(ROOT / "fixtures")))
HTTP_TIMEOUT = float(env("HTTP_TIMEOUT", "60"))
# A write may wait for synchronous webhook delivery: 3 attempts with a 30 s read timeout (D24).
SLOW_HTTP_TIMEOUT = float(env("SLOW_HTTP_TIMEOUT", "150"))
LIST_PAGE_SIZE = int(env("LIST_PAGE_SIZE", "100"))
LIST_MAX_PAGES = int(env("LIST_MAX_PAGES", "500"))

# UI tests (step 60): base URL of the UI, timeouts and headless mode.
UI_URL = env("UI_URL", "http://localhost:4533").rstrip("/")
UI_TIMEOUT_MS = int(env("UI_TIMEOUT_MS", "20000"))
UI_HEADLESS = env("UI_HEADLESS", "1") != "0"
UI_BROWSER = env("UI_BROWSER", "chromium")

# Not in the build profile (questions in COVERAGE.md): health URL, short-lived token client.
HEALTH_URL = env("HEALTH_URL")
SHORT_TOKEN_CLIENT = env("SHORT_TOKEN_CLIENT")
SHORT_TOKEN_LIFESPAN_SECONDS = float(env("SHORT_TOKEN_LIFESPAN_SECONDS", "10"))
