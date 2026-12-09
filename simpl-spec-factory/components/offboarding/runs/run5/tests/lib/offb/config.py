"""Suite configuration. Everything comes from environment variables (build profile, tests.environment).

The defaults are the values of build.yaml so a developer can run the suite against the local stack
without exporting anything; the orchestrator passes the same names explicitly.
"""
import os


def _env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = _env("API_URL", "http://localhost:8486").rstrip("/")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = _env("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUDIENCE_CLIENT = _env("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
OTHER_ISSUER_TOKEN_URL = _env(
    "OTHER_ISSUER_TOKEN_URL", "http://localhost:8483/realms/other/protocol/openid-connect/token")
KAFKA_BOOTSTRAP = _env("KAFKA_BOOTSTRAP", "localhost:8485")
KAFKA_TOPIC = _env("KAFKA_TOPIC", "notifications")
STUBS_URL = _env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = _env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
UI_URL = _env("UI_URL", "http://localhost:4733").rstrip("/")
SHORT_EXPIRY_API_URL = _env("SHORT_EXPIRY_API_URL", "http://localhost:8484").rstrip("/")
LOCK_TTL_API_URL = _env("LOCK_TTL_API_URL", SHORT_EXPIRY_API_URL).rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8489").rstrip("/")
BACKEND_CONTAINER = _env("BACKEND_CONTAINER", "offb-factory-run5-backend-1")
KAFKA_CONTAINER = _env("KAFKA_CONTAINER", "offb-factory-run5-kafka-1")
POSTGRES_CONTAINER = _env("POSTGRES_CONTAINER", "offb-factory-run5-postgres-1")
POSTGRES_OWNER_USER = _env("POSTGRES_OWNER_USER", "offboarding_owner")
POSTGRES_DB = _env("POSTGRES_DB", "offboarding")
POSTGRES_APP_ROLE = _env("POSTGRES_APP_ROLE", "offboarding")
# The second backend (api_short_expiry, LOCK_TTL_API_URL) has no container name in the build profile.
# When this variable is empty the suite finds it with 'docker ps --filter publish=<port>'.
LOCK_TTL_CONTAINER = _env("LOCK_TTL_CONTAINER", "")
TEST_CLOCK_URL = _env("TEST_CLOCK_URL", "http://localhost:8487/test/clock")

# Paths of the stubbed neighbours inside WireMock 'stubs' (decision E102).
IDP_BASE = _env("STUB_IDP_PATH", "/idp/tier1/v2")
CATALOGUE_BASE = _env("STUB_CATALOGUE_PATH", "/catalogue/v1")
ONBOARDING_BASE = _env("STUB_ONBOARDING_PATH", "/onboarding/v1")
USERSROLES_BASE = _env("STUB_USERSROLES_PATH", "/usersroles")

# Values of the stack (decision E121) used to render the expected e-mail.
DATA_SPACE_NAME = _env("NOTICE_DATA_SPACE_NAME", "Example Health Data Space")
AUTHORITY_NAME = _env("NOTICE_AUTHORITY_NAME", "Example Governance Authority")
AUTHORITY_CONTACT = _env("NOTICE_AUTHORITY_CONTACT", "support@ga.example")
TIME_ZONE = _env("NOTICE_TIME_ZONE", "Europe/Brussels")

AGENT_POOL = [f"agent-{i:02d}.example" for i in range(1, 61)]

HTTP_TIMEOUT = float(_env("HTTP_TIMEOUT", "90"))

HERE = os.path.dirname(os.path.abspath(__file__))
WORK = os.path.abspath(os.path.join(HERE, "..", ".."))
FIXTURES = os.path.join(WORK, "fixtures")
