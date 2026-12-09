"""Configuration: environment variables only (defaults are the build profile values)."""
import os


def env(name, default=None):
    v = os.environ.get(name)
    return v if v not in (None, "") else default


API_URL = env("API_URL", "http://localhost:8486").rstrip("/")
API_BASE = API_URL + "/v1"
MANAGEMENT_URL = env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = env("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUDIENCE_CLIENT = env("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
OTHER_ISSUER_TOKEN_URL = env("OTHER_ISSUER_TOKEN_URL",
                             "http://localhost:8483/realms/other/protocol/openid-connect/token")
KAFKA_BOOTSTRAP = env("KAFKA_BOOTSTRAP", "localhost:8485")
KAFKA_TOPIC = env("KAFKA_TOPIC", "notifications")
STUBS_URL = env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
UI_URL = env("UI_URL", "http://localhost:4733").rstrip("/")
SHORT_EXPIRY_API_URL = env("SHORT_EXPIRY_API_URL", "http://localhost:8484").rstrip("/")
LOCK_TTL_API_URL = env("LOCK_TTL_API_URL", SHORT_EXPIRY_API_URL).rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8489").rstrip("/")
BACKEND_CONTAINER = env("BACKEND_CONTAINER", "offb-factory-run6-backend-1")
KAFKA_CONTAINER = env("KAFKA_CONTAINER", "offb-factory-run6-kafka-1")
POSTGRES_CONTAINER = env("POSTGRES_CONTAINER", "offb-factory-run6-postgres-1")
POSTGRES_OWNER_USER = env("POSTGRES_OWNER_USER", "offboarding_owner")
TEST_CLOCK_URL = env("TEST_CLOCK_URL", MANAGEMENT_URL + "/test/clock")
# The lock-test backend container: discovered by its published port unless given.
LOCKTEST_CONTAINER = env("LOCKTEST_CONTAINER", None)

# stub base paths (decision E102); the path tails are matched tolerantly (see support/model.py)
IDP_BASE = "/idp/tier1/v2"
CATALOGUE_BASE = "/catalogue/v1"
ONBOARDING_BASE = "/onboarding/v1"
USERSROLES_BASE = "/usersroles"

AGENT_POOL = ["agent-%02d.example" % i for i in range(1, 61)]
VALIDATE_STUBS = env("VALIDATE_STUBS", "1") != "0"
