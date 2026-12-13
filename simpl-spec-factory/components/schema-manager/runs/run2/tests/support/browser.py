"""Playwright browser for the @ui scenarios (step 60).

One browser per run, one new browser context per scenario. A context is never created from a
stored state (no storage_state, no persistent profile), so every scenario starts without cookies,
local storage or an identity provider session and logs in through the login page itself."""
import os
import re
from urllib.parse import parse_qs, urlparse

from . import config

_pw = None
_browser = None


def browser():
    global _pw, _browser
    if _browser is None:
        from playwright.sync_api import sync_playwright
        _pw = sync_playwright().start()
        _browser = _pw.chromium.launch(headless=config.UI_HEADLESS)
    return _browser


def stop():
    global _pw, _browser
    if _browser is not None:
        _browser.close()
        _browser = None
    if _pw is not None:
        _pw.stop()
        _pw = None


# Chromium does not expose multipart bodies that hold a File to Playwright. This script records
# what the page hands to fetch or XMLHttpRequest (form field names, values, file names, or the
# text body) and passes it to the test through a binding. It touches no element of the build.
_RECORD_SCRIPT = """
(() => {
  if (window.__uiRecordInstalled) return;
  window.__uiRecordInstalled = true;
  const describe = (body) => {
    if (typeof FormData !== 'undefined' && body instanceof FormData) {
      const form = {};
      for (const [k, v] of body.entries()) form[k] = (typeof File !== 'undefined' && v instanceof File) ? 'file:' + v.name : String(v);
      return {form};
    }
    if (typeof body === 'string') return {text: body};
    return null;
  };
  const record = (method, url, body) => {
    try {
      const d = describe(body);
      if (d && window.__uiRecord) window.__uiRecord(Object.assign({method: String(method || 'GET').toUpperCase(), url: new URL(url, location.href).href}, d));
    } catch (e) {}
  };
  const origFetch = window.fetch;
  window.fetch = function (input, init) {
    const url = typeof input === 'string' ? input : (input && input.url) || String(input);
    const method = (init && init.method) || (input && input.method) || 'GET';
    record(method, url, init && init.body);
    return origFetch.apply(this, arguments);
  };
  const origOpen = XMLHttpRequest.prototype.open, origSend = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function (m, u) { this.__uiM = m; this.__uiU = u; return origOpen.apply(this, arguments); };
  XMLHttpRequest.prototype.send = function (body) { record(this.__uiM, this.__uiU, body); return origSend.apply(this, arguments); };
})();
"""


def open_scenario(context):
    """Fresh context and page; records the API calls the UI makes."""
    ctx = browser().new_context(accept_downloads=True, storage_state=None)
    ctx.set_default_timeout(config.UI_TIMEOUT_MS)
    context.ui_sent = []

    def on_record(_source, entry):
        url = urlparse(entry.get("url", ""))
        entry["path"] = url.path
        entry["query"] = {k: v[-1] for k, v in parse_qs(url.query, keep_blank_values=True).items()}
        context.ui_sent.append(entry)
    ctx.expose_binding("__uiRecord", on_record)
    ctx.add_init_script(_RECORD_SCRIPT)
    page = ctx.new_page()
    context.ui_ctx = ctx
    context.page = page
    context.ui_requests = []
    context.ui_responses = []

    def on_request(req):
        if req.resource_type not in ("fetch", "xhr"):
            return
        context.ui_requests.append(_describe(req))

    def on_response(resp):
        req = resp.request
        if req.resource_type not in ("fetch", "xhr"):
            return
        entry = _describe(req)
        entry["status"] = resp.status
        entry["response"] = resp  # the body is read later, outside the event handler
        context.ui_responses.append(entry)

    page.on("request", on_request)
    page.on("response", on_response)
    return page


def close_scenario(context, scenario):
    ctx = getattr(context, "ui_ctx", None)
    if ctx is None:
        return
    try:
        if scenario.status == "failed" and getattr(context, "page", None) is not None:
            out = os.path.join(config.WORK_DIR, "reports", "ui-screens")
            os.makedirs(out, exist_ok=True)
            safe = re.sub(r"[^A-Za-z0-9_.-]+", "_", scenario.name)[:120]
            context.page.screenshot(path=os.path.join(out, safe + ".png"), full_page=True)
    except Exception:
        pass
    try:
        ctx.close()
    finally:
        context.ui_ctx = None


def _describe(req):
    url = urlparse(req.url)
    post = None
    try:
        post = req.post_data_buffer
    except Exception:
        post = None
    return {
        "method": req.method,
        "url": req.url,
        "path": url.path,
        "query": {k: v[-1] for k, v in parse_qs(url.query, keep_blank_values=True).items()},
        "post": post,
        "content_type": req.headers.get("content-type", ""),
    }


def response_body(entry):
    """JSON body of a recorded response, or None."""
    if "body" not in entry:
        entry["body"] = None
        try:
            if "json" in (entry["response"].headers.get("content-type") or ""):
                entry["body"] = entry["response"].json()
        except Exception:
            entry["body"] = None
    return entry["body"]


def multipart_fields(entry):
    """Names and values of the parts of a multipart request body (file parts give the file name)."""
    body, ctype = entry.get("post"), entry.get("content_type", "")
    m = re.search(r"boundary=(?:\"([^\"]+)\"|([^;]+))", ctype)
    if not body or not m:
        return {}
    boundary = (m.group(1) or m.group(2)).strip().encode()
    fields = {}
    for part in body.split(b"--" + boundary):
        head, sep, value = part.partition(b"\r\n\r\n")
        if not sep:
            continue
        hm = re.search(rb'name="([^"]*)"', head)
        if not hm:
            continue
        name = hm.group(1).decode("utf-8", "replace")
        fm = re.search(rb'filename="([^"]*)"', head)
        if value.endswith(b"\r\n"):
            value = value[:-2]
        fields[name] = ("file:" + fm.group(1).decode("utf-8", "replace")) if fm else value.decode("utf-8", "replace")
    return fields
