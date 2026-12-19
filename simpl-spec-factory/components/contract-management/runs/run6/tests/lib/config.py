"""All configuration comes from environment variables (defaults are the test profile of build.yaml)."""
import os


def env(name, default):
    return os.environ.get(name, default)


API_URL = env("API_URL", "http://localhost:8590/contract/v1").rstrip("/")
UI_BACKEND_URL = env("UI_BACKEND_URL", "http://localhost:8591/contract-ui/v1").rstrip("/")
HEALTH_URL = env("HEALTH_URL", "http://localhost:8590/health")
UI_BACKEND_HEALTH_URL = env("UI_BACKEND_HEALTH_URL", "http://localhost:8591/health")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8593/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "contract-manager-ui")
USER_PASSWORD = env("USER_PASSWORD", "Password1!")
KAFKA_BOOTSTRAP = env("KAFKA_BOOTSTRAP", "127.0.0.1:8595")
KAFKA_TOPIC = env("KAFKA_TOPIC", "notifications")
STUBS_URL = env("STUBS_URL", "http://localhost:8596").rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8599/contract/v1").rstrip("/")

KEY_CONNECTOR = env("CM_API_KEY_CONNECTOR", "test-key-connector")
KEY_UI_BACKEND = env("CM_API_KEY_UI_BACKEND", "test-key-ui-backend")
KEY_MONITORING = env("CM_API_KEY_MONITORING", "test-key-monitoring")
KEY_PLAIN = env("CM_API_KEY_PLAIN", "test-key-plain")
KEY_UI = env("UI_API_KEY", "test-key-contract-manager")

PARTICIPANT_ID = env("PARTICIPANT_ID", "did:web:participant.self.test")
COUNTERPARTY_ID = env("COUNTERPARTY_ID", "did:web:participant.counterparty.test")
OFFER_TIMEOUT_SECONDS = int(env("OFFER_TIMEOUT_SECONDS", "20"))
ESTABLISHMENT_TIMEOUT_SECONDS = int(env("ESTABLISHMENT_TIMEOUT_SECONDS", "30"))
CONTRACT_UI_FRONTEND_URL = env("CONTRACT_UI_FRONTEND_URL", "http://frontend.test").rstrip("/")
CONSENT_UI_URL = env("CONSENT_UI_URL", "http://stubs:8080/consent-ui").rstrip("/")
BREAKER_WAIT_SECONDS = int(env("BREAKER_WAIT_SECONDS", "32"))
POLL_TIMEOUT = float(env("POLL_TIMEOUT_SECONDS", "10"))
POLL_INTERVAL = 0.5

TRUSTED_PROVIDER_ISSUER = env("TRUSTED_PROVIDER_ISSUER", "did:web:issuer.provider.test")
TRUSTED_CONSUMER_ISSUER = env("TRUSTED_CONSUMER_ISSUER", "did:web:issuer.consumer.test")
TRUSTED_FEDERATED_ISSUER = env("TRUSTED_FEDERATED_ISSUER", "did:web:issuer.federated.test")
UNTRUSTED_ISSUER = "did:web:issuer.unknown.test"

USERS = {"writer": "cm-writer", "reader": "cm-reader", "norole": "cm-norole"}

STUB_PREFIXES = {
    "connector": "/connector",
    "vc-issuer": "/vc-issuer",
    "signer": "/signer",
    "wallet": "/wallet",
    "counterparty": "/counterparty",
    "consent": "/consent",
    "consent-ui": "/consent-ui",
    "participants": "/participants",
}
