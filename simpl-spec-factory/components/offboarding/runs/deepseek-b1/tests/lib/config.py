"""Configuration from environment variables only. Defaults follow build.yaml."""
import os


def _env(name, default):
    return os.environ.get(name) or default


def api_base(url):
    """The API base always ends in exactly one /v1 (paths in the suite never repeat it)."""
    url = url.rstrip("/")
    if url.endswith("/v1"):
        url = url[:-3]
    return url + "/v1"


API_URL = api_base(_env("API_URL", "http://localhost:8486"))
SHORT_EXPIRY_API_URL = api_base(_env("SHORT_EXPIRY_API_URL", "http://localhost:8484"))
LOCK_TTL_API_URL = api_base(_env("LOCK_TTL_API_URL", _env("SHORT_EXPIRY_API_URL", "http://localhost:8484")))
STORE_DOWN_API_URL = api_base(_env("STORE_DOWN_API_URL", "http://localhost:8489"))
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TEST_CLOCK_URL = _env("TEST_CLOCK_URL", MANAGEMENT_URL + "/test/clock")
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
OTHER_ISSUER_TOKEN_URL = _env("OTHER_ISSUER_TOKEN_URL", "http://localhost:8483/realms/other/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = _env("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUDIENCE_CLIENT = _env("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
PASSWORD_SUFFIX = _env("PASSWORD_SUFFIX", "-pw")

STUBS_URL = _env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = _env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
KAFKA_BOOTSTRAP = _env("KAFKA_BOOTSTRAP", "127.0.0.1:8485").replace("localhost", "127.0.0.1")
KAFKA_TOPIC = _env("KAFKA_TOPIC", "notifications")

BACKEND_CONTAINER = _env("BACKEND_CONTAINER", "")
LOCKTEST_CONTAINER = _env("LOCKTEST_CONTAINER", "")
KAFKA_CONTAINER = _env("KAFKA_CONTAINER", "")
POSTGRES_CONTAINER = _env("POSTGRES_CONTAINER", "")
POSTGRES_OWNER_USER = _env("POSTGRES_OWNER_USER", "offboarding_owner")
POSTGRES_APP_USER = _env("POSTGRES_APP_USER", "offboarding")
POSTGRES_DB = _env("POSTGRES_DB", "offboarding")

# Notice values of the stack (E121)
DATA_SPACE_NAME = _env("DATA_SPACE_NAME", "Example Health Data Space")
AUTHORITY_NAME = _env("AUTHORITY_NAME", "Example Governance Authority")
AUTHORITY_CONTACT = _env("AUTHORITY_CONTACT", "support@ga.example")
TIME_ZONE = _env("GA_TIME_ZONE", "Europe/Brussels")
