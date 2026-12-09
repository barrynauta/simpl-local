"""Steps of the documents area: eIDAS fetch and attributes, concurrent comment and document
calls (D61), document file names and comment timestamps."""
import base64
import datetime as _dt
import json
import os
import threading

from behave import step

import _types  # noqa: F401
from obtest import auth, domain, stubs
from obtest.http import call, expect
from obtest.resolve import get_path
from obtest.stepsupport import R, who


# ---- eIDAS -----------------------------------------------------------------------------

@step('{user:U} has fetched the eIDAS document "{doc:Q}" of "{name:Q}"')
def has_fetched_eidas(context, user, doc, name):
    req = domain.get_request(context, name)
    d = domain.find_document(req, R(context, doc))
    expect(call(context, "POST", f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}/eidasAttributes",
                who(context, user), record=False), 204)
    domain.get_request(context, name)


@step('the Tier 1 authentication provider received an eIDAS document request for {user:U}')
def t1auth_called(context, user):
    sub = auth.user_claims(who(context, user))["sub"]
    calls = stubs.requests_to(f"/t1auth/eidas/{sub}", "GET", context.stub_since)
    assert calls, f"no eIDAS document request for {sub}"


@step('{user:U} learns the eIDAS attributes of its document "{doc:Q}" through a probe request')
def learn_eidas(context, user, doc):
    """Creates a probe request on the current template, fetches the eIDAS document and reads
    its attributes, so later rules can name an attribute that is (or is not) in the document.
    Saves: EA (catalogue attribute present in the document), EAVAL (its value as text),
    EA_ABSENT (a catalogue attribute of the same person type missing from the document),
    EA_ALPHA and EA_ALPHAVAL (a present attribute whose value has letters)."""
    u = who(context, user)
    domain.create_request(context, u, "PROBE")
    has_fetched_eidas(context, user, doc, "PROBE")
    req = context.vars["PROBE"]
    d = domain.find_document(req, R(context, doc))
    resp = expect(call(context, "GET", f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}/eidasAttributes",
                       u, record=False), 200)
    present = [a for a in resp.json() if a.get("value") not in (None, "")]
    assert present, "the eIDAS document holds no attribute with a value"
    catalogue = domain.eidas_attributes(context)

    def key(a):
        return a.get("uri") or a.get("friendlyName")

    present_keys = {key(a) for a in present}
    first = present[0]
    match = [c for c in catalogue if key(c) == key(first)]
    assert match, f"attribute {key(first)} of the document is not in GET /eidasAttributes"
    context.vars["EA"] = match[0]
    context.vars["EAVAL"] = str(first["value"])
    absent = [c for c in catalogue if key(c) not in present_keys
              and c.get("personType") == match[0].get("personType")]
    if absent:
        context.vars["EA_ABSENT"] = absent[0]
    alpha = [a for a in present if any(ch.isalpha() for ch in str(a["value"]))]
    if alpha:
        m = [c for c in catalogue if key(c) == key(alpha[0])]
        if m:
            context.vars["EA_ALPHA"] = m[0]
            val = str(alpha[0]["value"])
            context.vars["EA_ALPHAVAL"] = val
            context.vars["EA_ALPHAVAL_SWAPPED"] = val.swapcase()
    context.vars["EAVAL_MISSING"] = str(first["value"]) + "-absent-" + context.rid


@step('the eIDAS rule execution "{rule:Q}" of "{name:Q}" has at least one remark')
def eidas_exec_remark(context, rule, name):
    req = domain.get_request(context, name)
    found = [e for d in req.get("documents", []) for e in (d.get("ruleExecutions") or [])
             if e.get("name") == R(context, rule)]
    assert found, f"no rule execution named {rule}"
    assert all(e.get("remarks") for e in found), f"no remarks: {found}"


# ---- documents -------------------------------------------------------------------------

@step('I save the base64 of the document fixture "{fixture:Q}" as "{name:Q}"')
def save_fixture_b64(context, fixture, name):
    with open(os.path.join(domain.FIXTURES, fixture), "rb") as fh:
        context.vars[name] = base64.b64encode(fh.read()).decode()


@step('the document "{doc:Q}" of "{name:Q}" has no file name')
def doc_no_filename(context, doc, name):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    assert not d.get("filename"), f"filename = {d.get('filename')!r}"


@step('the document "{doc:Q}" of "{name:Q}" has the file name "{filename:Q}"')
def doc_filename(context, doc, name, filename):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    assert d.get("filename") == R(context, filename), f"filename = {d.get('filename')!r}"


@step('the document "{doc:Q}" of "{name:Q}" is mandatory')
def doc_mandatory(context, doc, name):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    assert d.get("mandatory") is True, f"mandatory = {d.get('mandatory')!r}"


@step('the request "{name:Q}" holds {n:d} documents')
def doc_count(context, name, n):
    req = domain.get_request(context, name)
    assert len(req.get("documents", [])) == n, f"{len(req.get('documents', []))} documents"


@step('the request "{name:Q}" holds {n:d} comments')
def comment_count(context, name, n):
    req = domain.get_request(context, name)
    assert len(req.get("comments", [])) == n, f"{len(req.get('comments', []))} comments"


# ---- comments --------------------------------------------------------------------------

@step('the comment number {i:d} of "{name:Q}" was created within {seconds:d} seconds of now')
def comment_recent(context, i, name, seconds):
    req = domain.get_request(context, name)
    ts = get_path(req, f"comments.{i}.creationTimestamp")
    when = _dt.datetime.fromisoformat(ts.replace("Z", "+00:00"))
    if when.tzinfo is None:
        when = when.replace(tzinfo=_dt.timezone.utc)
    delta = abs((_dt.datetime.now(_dt.timezone.utc) - when).total_seconds())
    assert delta <= seconds, f"comment created {delta:.0f} s from now ({ts})"


# ---- concurrency (D61) -----------------------------------------------------------------

@step('{user:U} sends {n:d} concurrent comment or document calls {method:w} "{path:Q}" with body')
def concurrent_calls(context, user, n, method, path):
    u = who(context, user)
    auth.token(u)  # fetch the token once, before the threads start
    url = R(context, path)
    bodies = [json.loads(R(context, context.text).replace("#N#", str(i + 1))) for i in range(n)]
    results = [None] * n
    barrier = threading.Barrier(n)

    class _Sink:
        pass

    def worker(i):
        sink = _Sink()
        barrier.wait()
        try:
            results[i] = call(sink, method, url, u, body=bodies[i], base=context.api_base, record=False).status_code
        except Exception as exc:  # noqa: BLE001
            results[i] = repr(exc)

    threads = [threading.Thread(target=worker, args=(i,)) for i in range(n)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(120)
    context.concurrent_results = results


@step('every concurrent comment or document call answered {code:d}')
def concurrent_all(context, code):
    assert all(r == code for r in context.concurrent_results), context.concurrent_results


@step('I save the first eIDAS attribute of the catalogue as "{name:Q}"')
def first_eidas(context, name):
    attrs = domain.eidas_attributes(context)
    assert attrs, "GET /eidasAttributes is empty"
    context.vars[name] = attrs[0]


@step('the deployment documentation of the onboarding backend')
def deployment_documentation(context):
    raise NotImplementedError("@wip: deployment documentation is reviewed, not called")


@step('it names the property that enables the eIDAS login feature and says it is disabled by default')
def deployment_documentation_switch(context):
    raise NotImplementedError("@wip: deployment documentation is reviewed, not called")


@step('the probed eIDAS document provides "{names:Q}", else the scenario is skipped')
def eidas_probe_provides(context, names):
    """The test document is not fixed by a decision: when the probe could not learn a value
    the scenario needs, it is skipped with a reason instead of failing (review SR-20)."""
    missing = [n.strip() for n in names.split(",") if n.strip() not in context.vars]
    if missing:
        context.scenario.skip(f"the stub's eIDAS test document provides no {', '.join(missing)}")
