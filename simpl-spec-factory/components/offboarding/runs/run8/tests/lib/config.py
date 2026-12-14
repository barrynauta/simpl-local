"""Configuration only through environment variables; defaults from the build profile."""
import os


def env(name, default):
    return os.environ.get(name) or default


def v1(url):
    """Base address of the API, with exactly one /v1."""
    url = url.rstrip("/")
    return url if url.endswith("/v1") else url + "/v1"


PROJECT = env("COMPOSE_PROJECT", "offb-factory-run8")
API = v1(env("API_URL", "http://localhost:8486"))
SHORT = v1(env("SHORT_EXPIRY_API_URL", "http://localhost:8484"))
LOCK = v1(env("LOCK_TTL_API_URL", SHORT))
STORE_DOWN = v1(env("STORE_DOWN_API_URL", "http://localhost:8489"))
MGMT = env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TEST_CLOCK = env("TEST_CLOCK_URL", MGMT + "/test/clock")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
OTHER_ISSUER_TOKEN_URL = env("OTHER_ISSUER_TOKEN_URL", "http://localhost:8483/realms/other/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = env("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUD_CLIENT = env("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
STUBS = env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS = env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
KAFKA = env("KAFKA_BOOTSTRAP", "127.0.0.1:8485")
TOPIC = env("KAFKA_TOPIC", "notifications")
PG_OWNER = env("POSTGRES_OWNER_USER", "offboarding_owner")

CONTAINERS = {  # compose service -> environment variable
    "backend": "BACKEND_CONTAINER",
    "locktest": "LOCKTEST_CONTAINER",
    "kafka": "KAFKA_CONTAINER",
    "postgres": "POSTGRES_CONTAINER",
}

# decision E121: the notice values of the stack
DATA_SPACE = "Example Health Data Space"
AUTHORITY = "Example Governance Authority"
CONTACT = "support@ga.example"
TIME_ZONE = "Europe/Brussels"
