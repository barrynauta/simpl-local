"""Browser side of the UI scenarios (Playwright for Python).

Rules the helpers follow (step 60 brief):
- Elements are found by the visible texts, labels and column names the stories and the
  decisions give, matched case-insensitively. No test ids, CSS classes or routes of the build.
- The browser is started once per run; every scenario gets a new, empty browser context
  (no stored cookies, storage or sessions) and logs in through the identity provider.
- Every text check waits for the text with a timeout. The UI may read the API again after
  an action before it shows its final text.
"""
import json
import pathlib
import re
import time
from email.parser import BytesParser
from email.policy import default as email_default
from urllib.parse import parse_qs, urlparse

from . import config

_pw = None
_browser = None

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHOTS = ROOT / "reports" / "ui-screenshots"


def _browser_for(context):
    global _pw, _browser
    if _browser is None:
        from playwright.sync_api import sync_playwright
        _pw = sync_playwright().start()
        _browser = getattr(_pw, config.UI_BROWSER).launch(headless=config.UI_HEADLESS)
    return _browser


def shutdown(context):
    global _pw, _browser
    if _browser is not None:
        try:
            _browser.close()
        finally:
            _pw.stop()
            _browser, _pw = None, None


def rx(*alternatives):
    """Case-insensitive regex that matches one of the texts exactly (spaces trimmed)."""
    return re.compile(r"^\s*(?:" + "|".join(re.escape(a) for a in alternatives) + r")\s*\*?\s*$", re.I)


def norm(text):
    """Column and label names compared without case and spaces: 'SchemaType' == 'Schema type'."""
    return re.sub(r"[\s_*]+", "", (text or "")).casefold()


class UiSession:
    def __init__(self, context, bctx, page):
        self.context = context
        self.bctx = bctx
        self.page = page
        self.requests = []      # dicts: method, url, path, query, headers, body, response
        self.downloads = []
        self.stub_details = {}
        self.user = None
        self._bodies = {}

    @classmethod
    def start(cls, context):
        browser = _browser_for(context)
        bctx = browser.new_context(accept_downloads=True, locale="en-GB", viewport={"width": 1400, "height": 1000})
        bctx.set_default_timeout(config.UI_TIMEOUT_MS)
        page = bctx.new_page()
        s = cls(context, bctx, page)
        page.on("request", s._on_request)
        page.on("response", s._on_response)
        page.on("download", lambda d: s.downloads.append(d))
        # Chromium gives the body of a multipart upload only to an intercepted request: a
        # pass-through route on the API paths records it. Stubs added later run first.
        page.route(lambda url: "/schemas" in urlparse(url).path, s._capture_body)
        return s

    def _capture_body(self, route, request):
        try:
            body = request.post_data_buffer
        except Exception:
            body = None
        if body is not None:
            self._bodies[id(request)] = (request, body)
            for r in reversed(self.requests):
                if r["req"] is request:
                    r["body"] = body
                    break
        route.fallback()

    def close(self, scenario):
        if scenario.status == "failed":
            try:
                SHOTS.mkdir(parents=True, exist_ok=True)
                name = re.sub(r"[^A-Za-z0-9]+", "-", scenario.name)[:80]
                self.page.screenshot(path=str(SHOTS / f"{name}.png"), full_page=True)
            except Exception:
                pass
        self.bctx.close()

    # ---------------------------------------------------------------- network log
    def _on_request(self, req):
        u = urlparse(req.url)
        if "/schemas" not in u.path:
            return
        try:
            body = req.post_data_buffer
        except Exception:
            body = None
        if body is None and id(req) in self._bodies and self._bodies[id(req)][0] is req:
            body = self._bodies[id(req)][1]
        self.requests.append({"method": req.method, "url": req.url, "path": u.path,
                              "query": {k: v[0] for k, v in parse_qs(u.query, keep_blank_values=True).items()},
                              "headers": dict(req.headers), "body": body, "req": req, "response": None})

    def _on_response(self, resp):
        for r in reversed(self.requests):
            if r["req"] is resp.request:
                r["response"] = resp
                return

    def mark(self):
        return len(self.requests)

    def calls(self, method, path_suffix=None, since=0, path_regex=None):
        out = []
        for r in self.requests[since:]:
            if r["method"] != method:
                continue
            p = r["path"].rstrip("/")
            if path_suffix is not None and not p.endswith(path_suffix):
                continue
            if path_regex is not None and not re.search(path_regex, p):
                continue
            out.append(r)
        return out

    def wait_call(self, method, path_suffix, since=0, pred=None, timeout_ms=None, need_response=False, latest=False):
        deadline = time.time() + (timeout_ms or config.UI_TIMEOUT_MS) / 1000
        while True:
            found = self.calls(method, path_suffix, since)
            for r in (reversed(found) if latest else found):
                if (pred is None or pred(r)) and (not need_response or r["response"] is not None):
                    return r
            if time.time() > deadline:
                return None
            self.page.wait_for_timeout(100)

    def settle(self, ms=400):
        self.page.wait_for_timeout(ms)

    # ---------------------------------------------------------------- login
    def login(self, user):
        self.user = user
        page = self.page
        page.goto(config.UI_URL + "/")
        password = page.locator("input[type=password]")
        password.wait_for(state="visible", timeout=30000)
        page.get_by_label(re.compile(r"user\s*name|e-?mail", re.I)).first.fill(config.USERS.get(user, user))
        password.fill(config.USER_PASSWORD)
        page.get_by_role("button", name=re.compile(r"^\s*(sign in|log in|login)\s*$", re.I)).click()
        page.wait_for_url(lambda u: u.startswith(config.UI_URL), timeout=30000)
        page.wait_for_load_state("domcontentloaded")
        self.settle(800)

    def on_login_page(self):
        return self.page.locator("input[type=password]").count() > 0 and \
            not self.page.url.startswith(config.UI_URL)


def parse_multipart(content_type, body):
    """Fields of a multipart/form-data body: name -> {'filename', 'value'}."""
    if not body:
        return {}
    msg = BytesParser(policy=email_default).parsebytes(
        b"Content-Type: " + content_type.encode() + b"\r\nMIME-Version: 1.0\r\n\r\n" + body)
    fields = {}
    for part in msg.iter_parts():
        name = part.get_param("name", header="content-disposition")
        payload = part.get_payload(decode=True) or b""
        fields[name] = {"filename": part.get_filename(), "value": payload.decode("utf-8", "replace")}
    return fields


def response_json(r):
    resp = r.get("response")
    if resp is None:
        return None
    try:
        return json.loads(resp.body())
    except Exception as exc:
        print(f"response body of {r['method']} {r['url']} not readable: {exc}")
        return None


INLINE_JS = r"""(el) => {
  const ids = ((el.getAttribute('aria-describedby') || '') + ' ' + (el.getAttribute('aria-errormessage') || ''))
      .trim().split(/\s+/).filter(Boolean);
  const described = ids.map(id => document.getElementById(id)).filter(Boolean)
      .map(e => (e.innerText || '').trim()).filter(Boolean);
  let c = el;
  while (c.parentElement && c.parentElement.tagName !== 'FORM' &&
         c.parentElement.querySelectorAll('input,select,textarea').length <= 1) c = c.parentElement;
  const labels = Array.from(c.querySelectorAll('label')).map(l => (l.innerText || '').trim());
  return {invalid: el.getAttribute('aria-invalid'), described: described,
          container: (c.innerText || '').trim(), labels: labels};
}"""

ERROR_WORDS = re.compile(r"required|must|please|enter|select|choose|missing|empty|invalid|mandatory|provide|upload", re.I)


def inline_message(locator):
    """Text of an inline validation message next to a form control, or None."""
    info = locator.evaluate(INLINE_JS)
    for t in info["described"]:
        if t:
            return t
    rest = info["container"]
    for lab in info["labels"]:
        rest = rest.replace(lab, "")
    rest = rest.strip()
    if rest and ERROR_WORDS.search(rest):
        return rest
    return None
