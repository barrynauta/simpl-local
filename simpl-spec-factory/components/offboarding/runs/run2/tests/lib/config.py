"""All configuration comes from environment variables (defaults are the build profile values)."""
import os

def env(name, default=None):
    return os.environ.get(name, default)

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
BACKEND_CONTAINER = env("BACKEND_CONTAINER", "offb-factory-run2-backend-1")
KAFKA_CONTAINER = env("KAFKA_CONTAINER", "offb-factory-run2-kafka-1")
UI_URL = env("UI_URL", "http://localhost:4733")
# Test values of decision E107
DATA_SPACE_NAME = env("OFFBOARDING_DATA_SPACE_NAME", "Simpl Test Data Space")
AUTHORITY_NAME = env("OFFBOARDING_AUTHORITY_NAME", "Test Governance Authority")
AUTHORITY_CONTACT = env("OFFBOARDING_AUTHORITY_CONTACT", "governance@ga.example")
TIME_ZONE = env("OFFBOARDING_TIME_ZONE", "Europe/Brussels")
# Where the stack puts the stub bases (decision E102); the Offboarding service reads its own configuration
IDP_PREFIX = "/idp/tier1/v2"
CATALOGUE_PREFIX = "/catalogue/v1"
ONBOARDING_PREFIX = "/onboarding/v1"
USERSROLES_PREFIX = "/usersroles"
# Wait times in seconds; the stack keeps the durations the criteria measure (E107)
JOB_WAIT = float(env("JOB_WAIT_SECONDS", "30"))
LOCK_TTL = float(env("OFFBOARDING_LOCK_TTL_SECONDS", "120"))
