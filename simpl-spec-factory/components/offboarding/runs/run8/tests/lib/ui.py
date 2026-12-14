"""Browser helpers of the UI steps. Elements are found by the texts of specs/ux/texts.json only.

The participant list is the stubbed listParticipants of the Identity Provider (decision E109): ListStub writes one
mapping per filter, page and state of the participant the service may change.
"""
import itertools
import json
import os
import re
import time

from lib import config, contracts, wire, world

UI = (os.environ.get("UI_URL") or "http://localhost:4733").rstrip("/")
LIST = UI + "/identity-provider/participants"          # routes of decision E109 and SCREENS.md
with open(os.path.join(os.path.dirname(__file__), "..", "fixtures", "texts.json")) as f:
    TEXTS = json.load(f)
STATUSES = ("ACTIVE", "OFFBOARDING", "OFFBOARDED")
STATUS_TEXT = {s: TEXTS["participants.status." + s] for s in STATUSES}
TIMEOUT = 20


def t(key, **values):
    text = TEXTS[key]
    for name, value in values.items():
        text = text.replace("{%s}" % name, str(value))
    return text


def norm(text):
    return " ".join(text.split())


def wait(check, message, timeout=TIMEOUT):
    """Poll check() until truthy. message is a string or a function, read at the end."""
    end = time.time() + timeout
    error = None
    while True:
        try:
            value = check()
            if value:
                return value
        except Exception as e:  # the page is still changing
            error = e
        if time.time() > end:
            raise AssertionError("%s%s" % (message() if callable(message) else message,
                                           " (%s)" % str(error)[:200] if error else ""))
        time.sleep(0.2)


def text_of(locator):
    return norm(locator.inner_text(timeout=2000))


def has_text(locator, *texts, timeout=TIMEOUT):
    seen = [""]

    def check():
        seen[0] = text_of(locator)
        return all(norm(x) in seen[0] for x in texts)

    wait(check, lambda: "expected %r in %r" % ([x for x in texts if norm(x) not in seen[0]], seen[0][:900]), timeout)


def label(key):
    """An accessible name that begins with the visible words (label in name, U21)."""
    text = key if key not in TEXTS else TEXTS[key]
    return re.compile(r"^\s*%s(?![\w-])" % re.escape(text))


def action(scope, key):
    return scope.get_by_role("button", name=label(key)).or_(scope.get_by_role("link", name=label(key)))


def button(scope, key):
    """A dialog button by its visible text (an icon button named the same has no text)."""
    text = TEXTS[key]
    return scope.get_by_role("button", name=text, exact=True).filter(has_text=text)


class ListStub:
    """listParticipants of the Identity Provider stub."""
    OWNER = "ui-list"

    def __init__(self):
        self.entries = []        # participants in list order
        self.no_authority = set()  # ids answered without isAuthority
        self.dynamic = None      # the participant whose status the service may change

    def remove(self):
        wire.stubs.remove(self.OWNER)

    def item(self, p, status):
        body = p.body(status)
        cred = next(iter(p.credentials.values()), None)
        cid = cred.id if cred else world.new_credential_id()
        cstatus = {"ACTIVE": "VALID", "OFFBOARDING": "SUSPENDED", "OFFBOARDED": "REVOKED"}[status]
        body["credential"] = {"credentialId": cid, "status": cstatus}
        contracts.validate(body, "idp-tier1-changes.yaml", "ParticipantDetailResponse")
        if p.id in self.no_authority:
            del body["isAuthority"]
        return body

    def install(self):
        self.remove()
        dynamic = self.dynamic if self.dynamic in self.entries else None
        states = ["Started", "OFFBOARDING", "OFFBOARDED"] if dynamic else [None]
        subsets = [()] + [c for n in (1, 2, 3) for c in itertools.combinations(STATUSES, n)]
        for state in states:
            now = {p.id: p.status for p in self.entries}
            if state and state != "Started":
                now[dynamic.id] = state
            for chosen in subsets:
                found = [p for p in self.entries if not chosen or now[p.id] in chosen]
                query = {"statuses": {"hasExactly": [{"equalTo": s} for s in chosen]} if chosen
                         else {"absent": True}}
                for page in range(max(1, (len(found) + 9) // 10)):
                    body = {"page": page, "pageSize": 10, "total": len(found),
                            "items": [self.item(p, now[p.id]) for p in found[page * 10:page * 10 + 10]]}
                    params = dict(query, page={"equalTo": str(page)}) if page else query
                    mapping = {"priority": 1 if page else 2,
                               "request": {"method": "GET", "urlPath": world.IDP + "/participants",
                                           "queryParameters": params},
                               "response": world.response(200, body)}
                    if state:
                        mapping["scenarioName"] = "status-%s-g%d" % (dynamic.id, dynamic.generation)
                        mapping["requiredScenarioState"] = state
                    wire.stubs.add(mapping, self.OWNER)


class Browser:
    """One Chromium for the run, one fresh context (no stored session) per login."""

    def __init__(self):
        from playwright.sync_api import sync_playwright
        self.pw = sync_playwright().start()
        self.chromium = self.pw.chromium.launch()
        self.context = self.page = None

    def fresh(self):
        self.close_context()
        self.context = self.chromium.new_context(viewport={"width": 1400, "height": 1000}, locale="en-GB",
                                                 service_workers="block")
        self.page = self.context.new_page()
        self.page.set_default_timeout(TIMEOUT * 1000)
        self.requests = []
        self.dialogs = []
        self.page.on("request", lambda r: self.requests.append(r))
        self.page.on("dialog", self._dialog)
        return self.page

    def _dialog(self, dialog):
        # the leave questions are answered "stay"
        self.dialogs.append((dialog.type, dialog.message))
        dialog.dismiss()

    def login(self, user, url):
        page = self.fresh()
        page.goto(url)
        # the Keycloak login form (decision E101)
        page.locator("input[name=username]").fill(user)
        page.locator("input[name=password]").fill(user + "-pw")
        page.locator("[type=submit]").click()
        page.wait_for_url(UI + "/**")
        return page

    def close_context(self):
        if self.context:
            try:
                self.context.close()
            except Exception:
                pass
            self.context = self.page = None

    def stop(self):
        self.close_context()
        self.chromium.close()
        self.pw.stop()


def axe_violations(page):
    """WCAG 2.1 A and AA rules of axe, with label-content-name-mismatch switched on (REG-003)."""
    import axe_playwright_python
    path = os.path.join(os.path.dirname(axe_playwright_python.__file__), "axe.min.js")
    with open(path) as f:
        page.evaluate(f.read())
    result = page.evaluate("""async () => {
        const tags = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'];
        const ids = axe.getRules(tags).map(r => r.ruleId).concat(['label-content-name-mismatch']);
        return await axe.run(document, {runOnly: {type: 'rule', values: ids}}); }""")
    return ["%s (%s): %s" % (v["id"], v["impact"], "; ".join(str(n["target"]) for n in v["nodes"][:4]))
            for v in result["violations"]]
