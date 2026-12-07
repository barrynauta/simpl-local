"""All configuration comes from environment variables (defaults: the build profile)."""
import os


def env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = env("API_URL", "http://localhost:8486").rstrip("/")
MANAGEMENT_URL = env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "offboarding-tests")
SHORT_TOKEN_CLIENT = env("SHORT_TOKEN_CLIENT", "offboarding-tests-short")
OTHER_AUDIENCE_CLIENT = env("OTHER_AUDIENCE_CLIENT", "offboarding-tests-other-aud")
OTHER_ISSUER_TOKEN_URL = env("OTHER_ISSUER_TOKEN_URL", "http://localhost:8483/realms/other/protocol/openid-connect/token")
KAFKA_BOOTSTRAP = env("KAFKA_BOOTSTRAP", "localhost:8485")
KAFKA_TOPIC = env("KAFKA_TOPIC", "notifications")
STUBS_URL = env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
SHORT_EXPIRY_API_URL = env("SHORT_EXPIRY_API_URL", "http://localhost:8484").rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8489").rstrip("/")
BACKEND_CONTAINER = env("BACKEND_CONTAINER", "offb-factory-run4-backend-1")
KAFKA_CONTAINER = env("KAFKA_CONTAINER", "offb-factory-run4-kafka-1")
POSTGRES_CONTAINER = env("POSTGRES_CONTAINER", "offb-factory-run4-postgres-1")
TEST_CLOCK_URL = env("TEST_CLOCK_URL", "http://localhost:8487/test/clock")
SKIP_SLOW = env("SKIP_SLOW", "0") == "1"
# Time an attempt may take (call deadline 60 s) plus slack, used as the client timeout.
CLIENT_TIMEOUT = float(env("CLIENT_TIMEOUT", "90"))
# Problem type prefix of the service (decided contract).
PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"
# Stub base paths inside the stack (decision E102); the service reaches them, tests only set mappings.
IDP = "/idp/tier1/v2"
CATALOGUE = "/catalogue/v1"
ONBOARDING = "/onboarding/v1"
USERSROLES = "/usersroles"
CONTRACT_PATH = "/contract/v1/activeContractSummary"
USERS = ["operator1", "operator2", "operator3", "notary1", "usermgr1", "other1", "noroles1", "operator-clientrole"]
