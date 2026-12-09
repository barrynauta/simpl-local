"""Configuration of the suite. Everything comes from environment variables, with the
defaults of the build profile, so the suite runs unchanged against any implementation."""
import os


def env(name, default=None):
    value = os.environ.get(name)
    return value if value not in (None, "") else default


API_URL = env("API_URL", "http://localhost:8396").rstrip("/")
MANAGEMENT_URL = env("MANAGEMENT_URL", "http://localhost:8397").rstrip("/")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8393/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "onboarding-tests")
MAIL_API_URL = env("MAIL_API_URL", "http://localhost:8395").rstrip("/")
STUBS_URL = env("STUBS_URL", "http://localhost:8390").rstrip("/")
UI_URL = env("UI_URL", "http://localhost:4633").rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8399").rstrip("/")
EIDAS_OFF_API_URL = env("EIDAS_OFF_API_URL", "http://localhost:8394").rstrip("/")
EIDAS_OFF_UI_URL = env("EIDAS_OFF_UI_URL", "http://localhost:4634").rstrip("/")

# Optional: Keycloak admin access, used only to create throw-away users for scenarios
# that change or delete an account (a no-role user that becomes APPLICANT, DELETE /user).
KEYCLOAK_ADMIN_USER = env("KEYCLOAK_ADMIN_USER", "admin")
KEYCLOAK_ADMIN_PASSWORD = env("KEYCLOAK_ADMIN_PASSWORD", "admin")
KEYCLOAK_ADMIN_REALM = env("KEYCLOAK_ADMIN_REALM", "master")

# Optional: command that prints the backend's stdout (business log, D29). When absent the
# suite looks for the container that publishes the API port.
LOGS_CMD = env("LOGS_CMD")
COMPOSE_PROJECT = env("COMPOSE_PROJECT", "ob-factory-run3")

# Test users of decision E1: password = user name + '-pw'.
USER_PASSWORD_SUFFIX = env("USER_PASSWORD_SUFFIX", "-pw")

# Timing (decision E6 test durations): one HOUR of expiry lasts ONBOARDING_EXPIRY_HOUR_LENGTH.
EXPIRY_HOUR_SECONDS = float(env("EXPIRY_HOUR_SECONDS", "1"))
JOB_INTERVAL_SECONDS = float(env("JOB_INTERVAL_SECONDS", "2"))
MAIL_JOB_INTERVAL_SECONDS = float(env("MAIL_JOB_INTERVAL_SECONDS", "2"))
EVALUATION_WAIT_SECONDS = float(env("EVALUATION_WAIT_SECONDS", "40"))
MAIL_WAIT_SECONDS = float(env("MAIL_WAIT_SECONDS", "40"))
HTTP_TIMEOUT = float(env("HTTP_TIMEOUT", "30"))

# The validation stub (decision D60): https on 8443 inside the stack, host 'localhost'.
VALIDATION_BASE = env("VALIDATION_BASE", "https://localhost:8443/validation")

PROBLEM_PREFIX = "urn:problem-type:simpl:onboarding:"
