"""The toolkit of the UI cases: one object per scenario that prepares data through the API (as the API suite
does), opens fresh browser sessions and offers the page actions the criteria name.

Data rules (README): every scenario makes its own data with its run id. Applicant criteria run as a fresh
throw-away applicant account of the onboarding realm (observe.create_temp_applicant), so the landing page,
the request list and the creation rules see only this scenario's requests; the account and its requests
are removed when the scenario ends. eIDAS criteria use eidas1 (the only account whose token carries
idp=eidas), and the regression scenarios keep the users they name.
"""
import base64
import copy
import datetime
import json
import re
import time

from . import config, domain, observe, stubs, ui
from .http import call, ok

DP = "DATA_PROVIDER"
LABELS = {"CONSUMER": "Consumer", "DATA_PROVIDER": "Data Provider",
          "INFRASTRUCTURE_PROVIDER": "Infrastructure Provider", "APPLICATION_PROVIDER": "Application Provider"}
STATUS_TEXT = {"IN_PROGRESS": r"in[ _]progress", "EVALUATING": r"evaluating", "IN_REVIEW": r"in[ _]review",
               "APPROVED": r"approved", "REJECTED": r"rejected"}   # D28 labels, compared ignoring case

EIDAS_DOC = {"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity",
             "mandatory": False, "mimeType": "application/json", "type": "EIDAS"}

# Operations of the published contracts (fixtures/contracts), as (method, path pattern). Used to make the
# UI's own call fail in the browser ("the UI's call to X fails"); no build detail is involved.
OPERATIONS = {
    "getOnboardingTemplates": ("GET", r"/onboardingProcedureTemplates(\?.*)?$"),
    "fetchEidasAttributes": ("POST", r"/onboardingRequests/[^/]+/documents/[^/]+/eidasAttributes(\?.*)?$"),
    "getEidasDocumentAttributes": ("GET", r"/onboardingRequests/[^/]+/documents/[^/]+/eidasAttributes(\?.*)?$"),
    "uploadDocument": ("PATCH", r"/onboardingRequests/[^/]+/documents(\?.*)?$"),
    "updateParticipantCSR": ("PUT", r"/participants/[^/]+/csr(\?.*)?$"),
    "createCredential": ("POST", r"/participants/[^/]+/credentials(\?.*)?$"),
    "getCredential": ("GET", r"/credentials/[^/?]+(\?.*)?$"),
    "updateOnboardingRequest": ("PATCH", r"/onboardingRequests/[0-9a-fA-F-]{36}(\?.*)?$"),
    "getUserOnboardingData": ("GET", r"/user/onboardingData(\?.*)?$"),
    "createOnboardingRequest": ("POST", r"/onboardingRequests(\?.*)?$"),
}


def status_rx(status):
    return re.compile(STATUS_TEXT[status], re.I)


def fit_credential_id():
    """A base58btc sha384 digest (48 bytes, as the IdP contract describes credentialId) that also keeps
    the contract's maxLength 64: one leading zero byte, then 0x01, then 46 random bytes (64 characters)."""
    import os
    return domain.base58_encode(b"\x00\x01" + os.urandom(46))


class Kit:
    def __init__(self, context):
        self.context = context
        self.w = context.w
        self.s = None
        self.sessions = []
        self._applicant = None
        self.notes = []
        self.default_ptype = DP
        self.w.cleanups.append(self.close)

    # ------------------------------------------------------------ sessions

    def session(self, user=None, path=None, base=None):
        """A new browser context (no stored state), logged in as user when given."""
        s = ui.new_session(base)
        self.sessions.append(s)
        self.s = s
        if user:
            s.login(user, path)
        elif path:
            s.goto(path)
        return s

    def close(self):
        for s in self.sessions:
            s.close()
        self.sessions = []

    # ------------------------------------------------------------ people

    def applicant(self):
        """A fresh applicant account for this scenario; its requests and the account go at the end."""
        if self._applicant is None:
            name = observe.create_temp_applicant(self.w.rid)
            self._applicant = name

            def drop():
                for req in domain.all_requests():
                    if (req.get("applicant") or {}).get("username") == name:
                        domain.delete_request_any(req)
                observe.remove_temp_applicant(name)
            self.w.cleanups.insert(0, drop)   # cleanups run in reverse: this one runs last
        return self._applicant

    def clear_requests_of(self, user):
        for req in domain.all_requests():
            if (req.get("applicant") or {}).get("username") == user:
                domain.delete_request_any(req)

    # ------------------------------------------------------------ data

    def template(self, ptype=DP, overrides=None, documents=None, alias="T"):
        tid = domain.fresh_template(self.w, ptype, overrides, documents, alias=alias)
        self.w.current_ptype = ptype
        return tid

    def no_template(self, ptype):
        domain.clear_participant_type(ptype)
        domain.delete_template_of(ptype)

    def rule(self, alias, spec, template_id=None):
        if spec.get("type") == "content":
            stubs.install_validator(self.w.rid, spec.get("uri", "ok"), spec.get("outcome", "SUCCESS"),
                                    self.w.mappings)
        return domain.create_rule(self.w, alias, spec, template_id)

    def request(self, status="IN_PROGRESS", user=None, alias="R", ptype=None, organization=None):
        user = user or self.applicant()
        if ptype:
            self.w.current_ptype = ptype
        if ptype and ptype not in self.w.templates:
            self.template(ptype)
        if organization:
            domain.ensure_template(self.w, self.w.current_ptype or self.default_ptype)
            domain.create_request(self.w, user, alias, organization=organization)
            if status != "IN_PROGRESS":
                self.advance(alias, status, user)
        else:
            if not self.w.templates:
                self.template(self.w.current_ptype or self.default_ptype)
            domain.drive_to(self.w, user, alias, status)
        return domain.read_request(self.w, alias)

    def advance(self, alias, status, user):
        domain.upload_mandatory(self.w, user, alias)
        ok(domain.submit(self.w, user, alias), 200)
        domain.wait_status(self.w, alias, "IN_REVIEW")
        rid = self.w.objs[alias]["id"]
        if status == "APPROVED":
            ok(call(domain.NOTARY, "POST", f"/v1/onboardingRequests/{rid}/approve"), 200)
        elif status == "REJECTED":
            ok(call(domain.NOTARY, "POST", f"/v1/onboardingRequests/{rid}/reject",
                    {"rejectionCause": f"Rejected by the suite {self.w.rid}"}), 200)
        if status != "IN_REVIEW":
            domain.wait_status(self.w, alias, status)

    def rid_of(self, alias="R"):
        return self.w.objs[alias]["id"]

    def org(self, alias="R"):
        return self.w.objs[alias]["organization"]

    def read(self, alias="R"):
        return domain.read_request(self.w, alias)

    def request_document(self, alias="R", description=None, mime="application/pdf"):
        """The NOTARY requests an additional document (request in IN_REVIEW, D10)."""
        description = description or f"Bank statement {self.w.rid}"
        ok(call(domain.NOTARY, "POST", f"/v1/onboardingRequests/{self.rid_of(alias)}/documents",
                {"description": description, "mimeType": {"id": domain.ensure_mime(mime)}}), 200, 201)
        return description

    def request_revision(self, alias="R"):
        ok(call(domain.NOTARY, "POST", f"/v1/onboardingRequests/{self.rid_of(alias)}/requestRevision"), 200)
        domain.wait_status(self.w, alias, "IN_PROGRESS")

    def comment(self, user, text, alias="R"):
        ok(call(user, "POST", f"/v1/onboardingRequests/{self.rid_of(alias)}/comments", {"content": text}),
           200, 201)

    def link_credential(self, alias="R", user=None):
        cid = fit_credential_id()
        ok(call(user or self.w.objs[alias]["owner"], "PATCH", f"/v1/onboardingRequests/{self.rid_of(alias)}",
                {"credentialId": cid}), 200)
        return cid

    # ------------------------------------------------------------ Identity Provider answers (D78, E6)

    def _idp_example(self, path, method, code):
        op = stubs.contract("idp")["paths"][path][method]
        content = op["responses"][code]["content"]["application/json"]
        examples = content.get("examples") or {}
        value = next(iter(examples.values()))["value"] if examples else content.get("example")
        if isinstance(value, str):
            value = json.loads(value)
        return json.loads(json.dumps(value, default=str))

    def credential_stubs(self, participant_id, csr=True, csr_put=201, create=200, get=200, credential_id=None):
        """getParticipantCredentials (installedCSR present or not), updateParticipantCSR, createCredential
        and getCredential for one participant, with the contract's own example answers."""
        pid = participant_id
        listing = self._idp_example("/participants/{participantId}/credentials", "get", "200")
        if not csr:
            listing.pop("installedCSR", None)
        listing["self"] = f"/participants/{pid}/credentials?page=0&pageSize=10"
        for item in listing.get("items") or []:
            # The contract's example carries an id longer than its own maxLength (64): use a valid one.
            if isinstance(item, dict) and len(str(item.get("credentialId", ""))) > 64:
                item["credentialId"] = fit_credential_id()
        stubs.validate("idp", "CredentialsPagedResponse", listing)
        stubs.add_mapping({"request": {"method": "GET", "urlPathPattern": f".*/tier1/v2/participants/{pid}/credentials"},
                           "response": stubs.json_response(200, listing)}, self.w.mappings)
        if csr_put == 201:
            body = self._idp_example("/participants/{participantId}/csr", "put", "201")
            body["csr"] = (listing.get("installedCSR") or {}).get("csr") or body.get("csr", "")
            if "{{" in body["csr"]:
                body["csr"] = self._idp_example("/participants/{participantId}/csr", "get", "200")["csr"]
            stubs.validate("idp", "CsrResponse", body)
            resp = stubs.json_response(201, body)
        else:
            resp = stubs.json_response(csr_put, stubs.problem(csr_put, "Invalid CSR", "badRequest"),
                                       "application/problem+json")
        stubs.add_mapping({"request": {"method": "PUT", "urlPathPattern": f".*/tier1/v2/participants/{pid}/csr"},
                           "response": resp}, self.w.mappings)
        cred = self._idp_example("/participants/{participantId}/credentials", "post", "200")
        cred["credentialId"] = credential_id or fit_credential_id()
        if isinstance(cred.get("participant"), dict):
            cred["participant"]["id"] = pid
        stubs.validate("idp", "CredentialDetailResponse", cred)
        resp = stubs.json_response(200, cred) if create == 200 else stubs.json_response(
            create, stubs.problem(create, "Error", "internalServerError"), "application/problem+json")
        stubs.add_mapping({"request": {"method": "POST", "urlPathPattern": f".*/tier1/v2/participants/{pid}/credentials"},
                           "response": resp}, self.w.mappings)
        return cred

    def credential_get_stub(self, credential_id, status=200):
        cred = self._idp_example("/credentials/{credentialId}", "get", "200")
        cred["credentialId"] = credential_id
        resp = stubs.json_response(200, cred) if status == 200 else stubs.json_response(
            status, stubs.problem(status, "Error", "internalServerError"), "application/problem+json")
        stubs.add_mapping({"request": {"method": "GET", "urlPathPattern": f".*/tier1/v2/credentials/{credential_id}"},
                           "response": resp}, self.w.mappings)
        return cred

    def participant_id(self, alias="R"):
        req = self.read(alias)
        return req.get("participantId") or self.w.objs[alias].get("expectedParticipantId")

    # ------------------------------------------------------------ browser-side failures

    def fail_operation(self, s, operation, status=500):
        method, pattern = OPERATIONS[operation]
        rx = re.compile(pattern)

        def handler(route):
            req = route.request
            if req.method == method and rx.search(req.url.split("#")[0]):
                route.fulfill(status=status, content_type="application/problem+json",
                              body=json.dumps({"type": "about:blank", "title": "Stubbed failure",
                                               "status": status}))
            else:
                route.fallback()
        s.page.route("**/*", handler)

    # ------------------------------------------------------------ pages

    def open_applicant_request(self, s, alias="R"):
        s.goto(ui.APPLICANT_DETAIL.format(id=self.rid_of(alias)))
        s.text(self.org(alias))
        return s

    def open_admin_request(self, s, alias="R"):
        s.goto(ui.ADMIN_DETAIL.format(id=self.rid_of(alias)))
        s.text(self.org(alias))
        return s

    def open_procedures(self, s):
        s.goto(ui.PROCEDURES)
        s.page.get_by_role("tab").first.wait_for()
        return s

    def open_tab(self, s, name):
        """Select a tab by its name and return its panel. The page may still be starting when the tab shows,
        so the click is repeated until the tab reports itself selected (ARIA tab pattern)."""
        tab = s.page.get_by_role("tab", name=ui.ci(name)).first
        tab.wait_for()
        deadline = time.time() + ui.UI_WAIT / 1000
        while tab.get_attribute("aria-selected") != "true":
            if time.time() > deadline:
                raise AssertionError(f"the tab '{name}' cannot be selected")
            tab.click()
            for _ in range(8):
                if tab.get_attribute("aria-selected") == "true":
                    break
                time.sleep(0.25)
        s.settle()
        named = s.page.get_by_role("tabpanel", name=ui.ci(name))
        panel = named.first if named.count() else s.page.get_by_role("tabpanel").first
        panel.wait_for()
        return panel

    def open_template(self, s, ptype=DP):
        """Template detail: the participant type tab of the procedures page (SIMPL-4746), then its link."""
        self.open_procedures(s)
        panel = self.open_tab(s, LABELS[ptype])
        panel.get_by_text(ui.ci(LABELS[ptype])).first.wait_for()
        link = panel.get_by_role("link").filter(has_not_text=re.compile("define", re.I)).first
        link.wait_for()
        link.click()
        s.settle()
        s.page.get_by_role("heading", level=1, name=ui.ci(LABELS[ptype])).first.wait_for()
        s.page.get_by_role("tab").first.wait_for()
        return s

    def admin_list_filtered(self, s, organisation):
        s.goto(ui.ADMIN)
        s.field("Organisation name").fill(organisation)
        s.button(re.compile(r"^(search|filter|apply)", re.I)).click()
        s.settle()
        return s

    # ------------------------------------------------------------ assertions

    def require(self, condition, message):
        if not condition:
            raise AssertionError(message)

    def enabled(self, loc, message):
        loc.wait_for(state="visible")
        deadline = time.time() + ui.UI_WAIT / 1000
        while time.time() < deadline:
            if loc.is_enabled():
                return
            time.sleep(0.25)
        raise AssertionError(message + " (it is disabled)")

    def disabled(self, loc, message):
        loc.wait_for(state="visible")
        deadline = time.time() + ui.UI_WAIT / 1000
        while time.time() < deadline:
            if not loc.is_enabled():
                return
            time.sleep(0.25)
        raise AssertionError(message + " (it is enabled)")

    def absent(self, loc, message, wait_ms=1500):
        time.sleep(wait_ms / 1000)
        if loc.count() and loc.first.is_visible():
            raise AssertionError(message)

    def wait_status(self, alias, statuses, wait=None):
        domain.wait_status(self.w, alias, statuses, wait)

    def flag(self, container, label):
        """A checkbox flag shown with a label text (the criteria name the flags). Prefers a programmatic
        label; else a checkbox in the same container as the label text."""
        by_label = container.get_by_label(ui.ci(label))
        if by_label.count():
            return by_label.first
        container.get_by_text(re.compile(r"^\s*" + re.escape(label), re.I)).first.wait_for()
        boxes = container.get_by_role("checkbox").or_(container.get_by_role("switch"))
        self.require(boxes.count() > 0, f"no checkbox for the flag '{label}'")
        return boxes.first

    def today(self):
        return datetime.date.today().isoformat()


def b64(data):
    return base64.b64encode(data).decode()


def deep(obj):
    return copy.deepcopy(obj)
