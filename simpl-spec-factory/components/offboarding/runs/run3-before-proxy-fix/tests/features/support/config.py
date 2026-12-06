"""Configuration only through environment variables (defaults from the build profile)."""
import os


def _e(name, default):
    return os.environ.get(name, default)


API_URL = _e("API_URL", "http://localhost:8486").rstrip("/")
API_BASE = API_URL + "/v1"
MANAGEMENT_URL = _e("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TOKEN_URL = _e("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _e("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = _e("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUDIENCE_CLIENT = _e("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
OTHER_ISSUER_TOKEN_URL = _e("OTHER_ISSUER_TOKEN_URL", "http://localhost:8483/realms/other/protocol/openid-connect/token")
KAFKA_BOOTSTRAP = _e("KAFKA_BOOTSTRAP", "localhost:8485")
KAFKA_TOPIC = _e("KAFKA_TOPIC", "notifications")
STUBS_URL = _e("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = _e("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
UI_URL = _e("UI_URL", "http://localhost:4733")
SHORT_EXPIRY_API_URL = _e("SHORT_EXPIRY_API_URL", "http://localhost:8484").rstrip("/")
STORE_DOWN_API_URL = _e("STORE_DOWN_API_URL", "http://localhost:8489").rstrip("/")
BACKEND_CONTAINER = _e("BACKEND_CONTAINER", "offb-factory-run3-backend-1")
KAFKA_CONTAINER = _e("KAFKA_CONTAINER", "offb-factory-run3-kafka-1")
POSTGRES_CONTAINER = _e("POSTGRES_CONTAINER", "offb-factory-run3-postgres-1")
TEST_CLOCK_URL = _e("TEST_CLOCK_URL", "http://localhost:8487/test/clock")
POSTGRES_USER = _e("POSTGRES_USER", "offboarding")
POSTGRES_DB = _e("POSTGRES_DB", "offboarding")

# Values the component is configured with in the test stack (decision E107).
DATA_SPACE_NAME = _e("OFFBOARDING_DATA_SPACE_NAME", "Simpl Test Data Space")
AUTHORITY_NAME = _e("OFFBOARDING_AUTHORITY_NAME", "Test Governance Authority")
AUTHORITY_CONTACT = _e("OFFBOARDING_AUTHORITY_CONTACT", "governance@ga.example")
TIME_ZONE = _e("OFFBOARDING_TIME_ZONE", "Europe/Brussels")

# Operators (decision E101): password is the user name plus -pw.
PASSWORD_SUFFIX = _e("USER_PASSWORD_SUFFIX", "-pw")

SKIP_SLOW = _e("SKIP_SLOW", "0") == "1"
SKIP_FAULT = _e("SKIP_FAULT", "0") == "1"
HTTP_TIMEOUT = float(_e("HTTP_TIMEOUT", "100"))

# Stub path prefixes in the 'stubs' WireMock (decision E102).
IDP = "/idp/tier1/v2"
CATALOGUE = "/catalogue/v1"
ONBOARDING = "/onboarding/v1"
USERSROLES = "/usersroles"
AGENT_POOL_SIZE = int(_e("AGENT_POOL_SIZE", "60"))
