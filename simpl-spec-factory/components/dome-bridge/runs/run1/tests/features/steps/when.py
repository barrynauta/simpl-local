"""WHEN steps."""
import time

from behave import step, when, use_step_matcher

import config
import api
import flows
from api import call
from common import send, parallel, before_request, actor_for

use_step_matcher("re")


@when(r"(?:I|it|the Query Mapper Adapter) sends? (GET|POST|PUT|PATCH|DELETE) (/domeBridge/v1/\S*)(.*)")
def i_send(context, method, path, tail):
    user = None
    if context.step.name.startswith("the Query Mapper Adapter") and context.s.actor != "anonymous":
        user = "qma"
    if method == "PUT" and path.endswith("/discoveryConfiguration") and any(
            s.name == "no configuration is stored" or s.name.startswith("I receive 201")
            for s in context.scenario.all_steps):
        flows.remove_discovery()  # the criterion speaks of a create: start with no configuration
    send(context, method, path, tail, user)


@when(r"the Query Mapper Adapter sends the same search again")
def same_search(context):
    before_request(context)
    context.s.r = call("POST", "/searches", user="qma", body={"text": "translation"})


@when(r'both send PUT /domeBridge/v1/discoveryConfiguration with If-Match "2" at the same moment')
def both_put(context):
    def put():
        return call("PUT", "/discoveryConfiguration", body={"environment": "sandbox"}, if_match='"2"')
    context.s.data["pair"] = parallel(put, put)


@when(r"the publication connection is configured with credentialsSecretRef dome-credentials")
def configure(context):
    before_request(context)
    context.s.r = call("PUT", "/onboarding/publicationConnection",
                       body={"credentialsSecretRef": "dome-credentials"}, if_match=flows.onb_etag())
    assert context.s.r.status == 200, repr(context.s.r)


@when(r"two identical POST /domeBridge/v1/offerings requests for (svc-\d+) version 1.0 with a valid description arrive at the same moment")
def twice(context, name):
    sid = context.s.sid(name)
    api.token(config.USERS["publisher"])
    before_request(context)
    context.s.data["sid"] = sid
    context.s.data["pair"] = parallel(lambda: flows.publish(sid), lambda: flows.publish(sid))


def publish_now(context):
    sid = context.s.sid("svc-1")
    before_request(context)
    context.s.data["sid"] = sid
    context.s.r = flows.publish(sid)
    assert context.s.r.status == 202, repr(context.s.r)
    return sid


@when(r"the Bridge has made its first attempt(?: and 3 retries)?")
def attempts_made(context):
    sid = publish_now(context)
    n = 4 if "3 retries" in context.step.name else 1
    flows.wait_until(lambda: len(context.world.dome.journal.since(context.s.mark, "create", sid)) >= n,
                     config.PUBLISH_BOUND, f"{n} create attempts for {sid}")


@when(r"the Bridge retries")
def bridge_retries(context):
    sid = publish_now(context)
    flows.wait_offering(sid, ("PUBLISHED", "FAILED"), config.LOOKUP_BOUND)


@when(r"its lease expires")
def lease_expires(context):
    api.sh(f"docker start {context.s.data['container']}")
    api.wait_ready()
    time.sleep(config.LEASE)
