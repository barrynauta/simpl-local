"""Configuration of the suite. Everything comes from environment variables (build profile, tests.environment)."""
import os


def _env(name, default):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = _env("API_URL", "http://localhost:8486").rstrip("/")
API_BASE_PATH = _env("API_BASE_PATH", "/v1")
MANAGEMENT_URL = _env("MANAGEMENT_URL", "http://localhost:8487").rstrip("/")
TOKEN_URL = _env("TOKEN_URL", "http://localhost:8483/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = _env("TOKEN_CLIENT", "offboarding-tests")
KAFKA_BOOTSTRAP = _env("KAFKA_BOOTSTRAP", "localhost:8485")
KAFKA_TOPIC = _env("KAFKA_TOPIC", "notifications")
STUBS_URL = _env("STUBS_URL", "http://localhost:8480").rstrip("/")
AGENTS_ADMIN_URL = _env("AGENTS_ADMIN_URL", "http://localhost:8481").rstrip("/")
UI_URL = _env("UI_URL", "http://localhost:4733").rstrip("/")
SHORT_EXPIRY_API_URL = _env("SHORT_EXPIRY_API_URL", "http://localhost:8484").rstrip("/")
STORE_DOWN_API_URL = _env("STORE_DOWN_API_URL", "http://localhost:8489").rstrip("/")
BACKEND_CONTAINER = _env("BACKEND_CONTAINER", "offb-factory-run1-backend-1")
KAFKA_CONTAINER = _env("KAFKA_CONTAINER", "offb-factory-run1-kafka-1")

# Base paths of the neighbours inside the 'stubs' WireMock (decision E102).
IDP_PATH = _env("STUB_IDP_PATH", "/idp/tier1/v2")
CATALOGUE_PATH = _env("STUB_CATALOGUE_PATH", "/catalogue")
ONBOARDING_PATH = _env("STUB_ONBOARDING_PATH", "/onboarding")
USERSROLES_PATH = _env("STUB_USERSROLES_PATH", "/usersroles")
# Path of the contract check on an agent (decisions E103, D108).
CONTRACT_PATH = _env("STUB_CONTRACT_PATH", "/contract/v1/activeContractSummary")

# Values of decision E107 for the e-mail.
DATA_SPACE_NAME = _env("OFFBOARDING_DATA_SPACE_NAME", "Simpl Test Data Space")
AUTHORITY_NAME = _env("OFFBOARDING_AUTHORITY_NAME", "Test Governance Authority")
AUTHORITY_CONTACT = _env("OFFBOARDING_AUTHORITY_CONTACT", "governance@ga.example")
TIME_ZONE = _env("OFFBOARDING_TIME_ZONE", "Europe/Brussels")

# Test users of decision E101; password = user name + '-pw'. Override with USER_<NAME>=name:password.
DEFAULT_USERS = ["operator1", "operator2", "operator3", "notary1", "usermgr1", "other1", "noroles1"]


def user_credentials(name):
    override = os.environ.get("USER_" + name.upper())
    if override and ":" in override:
        user, password = override.split(":", 1)
        return user, password
    return name, name + "-pw"


# Aliases used in the criteria: O1 and O2 are the two operators of the four-eyes criteria.
USER_ALIASES = {"O1": "operator1", "O2": "operator2", "O3": "operator3"}

HTTP_TIMEOUT = float(_env("HTTP_TIMEOUT", "90"))
EXCLUDE_SLOW = _env("EXCLUDE_SLOW", "0") == "1"
