"""Per-scenario state: schema aliases, fixtures, webhook endpoints."""
import itertools
import re
import time
import uuid

from . import config

RUN_ID = uuid.uuid4().hex[:6].upper()
_counter = itertools.count(1)      # module level: never reset between scenarios

KIND_LOWER = {"data": "data", "application": "application", "infrastructure": "infrastructure"}


def fresh_name(label="S"):
    """Unique PascalCase alphanumeric schema name (3 to 64 characters)."""
    label = re.sub(r"[^A-Za-z0-9]", "", label)[:20] or "S"
    return f"Sm{RUN_ID}{next(_counter):04d}{label[0].upper()}{label[1:]}"[:64]


def fresh_token():
    return "tok" + uuid.uuid4().hex


def render_fixture(filename, kind="Data"):
    """Read a fixture and fill its placeholders. kind: Data, Application or Infrastructure."""
    text = (config.FIXTURES_DIR / filename).read_text()
    k = kind[:1].upper() + kind[1:].lower() if kind else "Data"
    return (text.replace("@@Kind@@", k)
                .replace("@@kind@@", k.lower())
                .replace("@@TOKEN@@", fresh_token())
                .replace("@@INTERNAL_BASE@@", config.INTERNAL_VOCABULARY_BASE)
                .replace("@@EXTERNAL_BASE@@", config.EXTERNAL_VOCABULARY_BASE))


class SchemaRef:
    def __init__(self, alias, name):
        self.alias = alias
        self.name = name
        self.schema_type = "RESOURCE"
        self.resource_type = None
        self.versions = {}       # version string -> uploaded Turtle text


def ui_name(label="S"):
    """Schema name for UI scenarios. GET /schemas orders by name (D31) and the UI shows the
    first page, so a UI schema must sort before every older schema: 'A' + a counter that
    goes down with time. Newer names sort first; pattern ^[A-Z][a-zA-Z0-9]*$."""
    label = re.sub(r"[^A-Za-z0-9]", "", label)[:16] or "S"
    stamp = 10 ** 14 - int(time.time() * 1000) * 10 - (next(_counter) % 10)
    return f"A{stamp:014d}{label[0].upper()}{label[1:]}"[:64]


class World:
    def __init__(self, namer=None):
        self.namer = namer or fresh_name
        self.schemas = {}
        self.endpoints = {}      # alias -> path on the receiver
        self.webhook_ids = {}    # endpoint alias -> webhookId
        self.cleanup_webhooks = set()
        self.cleanup_revoke = []  # (name, schemaType)
        self.marks = {}          # endpoint alias -> number of calls before the action
        self.last = None         # last response
        self.parallel = []       # responses of a parallel step
        self.parallel_names = []

    def ref(self, alias):
        if alias not in self.schemas:
            self.schemas[alias] = SchemaRef(alias, self.namer(alias))
        return self.schemas[alias]

    def subst(self, text):
        """Replace {Alias} by the schema name, {API} by the base URL, {RECEIVER:ep} by an endpoint URL."""
        def repl(m):
            key = m.group(1)
            if key == "API":
                return config.API_URL
            if key == "HEALTH_URL":
                if not config.HEALTH_URL:
                    raise AssertionError("HEALTH_URL is not set (question Q-ENV-1 in COVERAGE.md)")
                return config.HEALTH_URL
            if key.startswith("RECEIVER:"):
                return self.endpoint_url(key.split(":", 1)[1])
            return self.ref(key).name
        return re.sub(r"\{([A-Za-z][A-Za-z0-9:_]*)\}", repl, text)

    def endpoint_path(self, ep):
        if ep not in self.endpoints:
            self.endpoints[ep] = f"/hook/{RUN_ID.lower()}/{uuid.uuid4().hex}"
        return self.endpoints[ep]

    def endpoint_url(self, ep):
        return config.WEBHOOK_RECEIVER_URL_FROM_STACK + self.endpoint_path(ep)
