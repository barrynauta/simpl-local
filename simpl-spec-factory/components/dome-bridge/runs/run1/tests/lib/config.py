"""Configuration only through environment variables (defaults from the build profile)."""
import os
import sys
from urllib.parse import urlparse


def env(name, default):
    return os.environ.get(name) or default


API_URL = env("API_URL", "http://localhost:8696/domeBridge/v1").rstrip("/")
MANAGEMENT_URL = env("MANAGEMENT_URL", "http://localhost:8697").rstrip("/")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8693/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "dome-tests")
SHORT_TOKEN_CLIENT = env("SHORT_TOKEN_CLIENT", "dome-tests-short")
DOME_STUB_URL = env("DOME_STUB_URL", "http://localhost:8690").rstrip("/")
SCHEMA_STUB_URL = env("SCHEMA_STUB_URL", "http://localhost:8691").rstrip("/")
OPENBAO_URL = env("OPENBAO_URL", "http://localhost:8692").rstrip("/")
OPENBAO_TOKEN = os.environ.get("OPENBAO_TOKEN")  # else read from the openbao container, else "root"
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8699/domeBridge/v1").rstrip("/")

COMPOSE_PROJECT = env("COMPOSE_PROJECT", "dome-factory-run1")
LOG_CMD = env("LOG_CMD", f"docker compose -p {COMPOSE_PROJECT} logs --no-color --no-log-prefix")
BRIDGE_PORT = str(urlparse(API_URL).port or 80)
BRIDGE_CONTAINER = os.environ.get("BRIDGE_CONTAINER")  # else the container that publishes BRIDGE_PORT
STACK_SCRIPT = os.environ.get("STACK_SCRIPT")
QUICK_SEARCH_CMD = os.environ.get("QUICK_SEARCH_CMD") or (
    f"bash {STACK_SCRIPT} quick-search {{values}}" if STACK_SCRIPT else None)

# The suite's fake neighbours. WireMock ('dome', 'schemas') proxies every call to them.
FAKE_HOST = env("FAKE_HOST", "host.docker.internal")
FAKE_BIND = env("FAKE_BIND", "127.0.0.1" if sys.platform == "darwin" else "0.0.0.0")
FAKE_DOME_PORT = int(env("FAKE_DOME_PORT", "18690"))
FAKE_SCHEMA_PORT = int(env("FAKE_SCHEMA_PORT", "18691"))

DATA_SPACE_ID = env("DATA_SPACE_ID", "energy-ds")
EXT_REF = env("EXT_REF_ATTRIBUTE", "simplExternalReference")

RETRY_DELAYS = [float(x) for x in env("RETRY_DELAYS", "2,4,8").split(",")]
LEASE = float(env("LEASE_SECONDS", "15"))
CIRCUIT_OPEN = float(env("CIRCUIT_OPEN_SECONDS", "30"))
SLACK = float(env("DEADLINE_SLACK_SECONDS", "20"))  # four 5 s attempt time outs, which D22 leaves out

PUBLISH_BOUND = sum(RETRY_DELAYS) + LEASE + SLACK
LOOKUP_BOUND = 2 * sum(RETRY_DELAYS) + LEASE + SLACK

USERS = {
    "fm": env("FM_USER", "fm1"),
    "qma": env("QMA_USER", "qma1"),
    "publisher": env("PUBLISHER_USER", "publisher1"),
    "norole": env("NOROLE_USER", "norole1"),
}

PROBLEM = "urn:problem-type:simpl:domeBridge:"
QUICK_DEFAULT = ["name", "description", "category.name", "productSpecification.name"]
