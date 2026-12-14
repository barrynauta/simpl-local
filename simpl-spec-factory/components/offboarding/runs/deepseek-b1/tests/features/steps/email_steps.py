"""The e-mail notice on the topic notifications (OFFB-12)."""
import json
import re
import time

from behave import step, then, use_step_matcher

from lib import config, helpers
from lib.helpers import body, participant
from lib.kafka_reader import notifications

use_step_matcher("re")
P = r"(?P<name>[PQG])"
TEXTS = json.loads((helpers.ROOT / "fixtures/texts.json").read_text())
PARAGRAPHS = ["greeting", "what", "effects", "final", "contact", "reference"]


def text(key):
    value = TEXTS[key]
    return value if isinstance(value, str) else value.get("text", value.get("en"))


@then(r"exactly one EmailNotification for " + P + r" is published(?: within (?P<s>\d+) seconds)?")
def one_mail(context, name, s):
    p = participant(context, name)
    found = notifications.wait_for(p.id, 1, int(s or 20))
    assert found, "no message on the topic notifications for this participant"
    found = notifications.watch(p.id, 6)
    assert len(found) == 1, f"{len(found)} messages: {[m['raw'][:200] for m in found]}"
    context.mail = found[0]


@then(r"at least one EmailNotification for " + P + r" is published within (?P<s>\d+) seconds")
def some_mail(context, name, s):
    p = participant(context, name)
    found = notifications.wait_for(p.id, 1, int(s))
    assert found, "no message on the topic notifications for this participant"
    context.mail = found[0]


@then(r"no EmailNotification for " + P + r" is published within (?P<s>\d+) seconds")
def no_mail(context, name, s):
    p = participant(context, name)
    found = notifications.watch(p.id, int(s))
    assert not found, f"messages: {[m['raw'][:200] for m in found]}"


def rendered(context, name, finished):
    import datetime
    from zoneinfo import ZoneInfo
    p = participant(context, name)
    local = helpers.parse_time(finished).astimezone(ZoneInfo(config.TIME_ZONE))
    months = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October",
              "November", "December"]
    org = re.sub(r"[\x00-\x1f\x7f]", "", p.organization)
    values = {"organization": org, "dataSpaceName": config.DATA_SPACE_NAME,
              "offboardedAt": f"{local.day} {months[local.month - 1]} {local.year}",
              "governanceAuthorityName": config.AUTHORITY_NAME,
              "governanceAuthorityContact": config.AUTHORITY_CONTACT,
              "participantId": p.id, "offboardingId": context.attempt["id"]}

    def fill(key):
        out = text(key)
        for k, v in values.items():
            out = out.replace("{" + k + "}", v)
        return out
    return fill("offb.email.subject"), [fill("offb.email.body." + k) for k in PARAGRAPHS]


def words(value):
    return value.split()


@then(r"the message is the plain EmailNotification to the applicantEmail of " + P + r"")
def plain(context, name):
    p = participant(context, name)
    value = context.mail["value"]
    assert isinstance(value, dict), f"not JSON: {context.mail['raw'][:300]}"
    assert set(value) <= {"channel", "to", "subject", "message", "cc"}, f"members: {sorted(value)} (no envelope)"
    assert value.get("channel") == "email" and value.get("to") == p.email, value
    assert not value.get("cc"), f"cc is set: {value.get('cc')}"
    assert not [h for h in context.mail["headers"] if h.startswith("ce_")], "CloudEvents headers"


@then(r"subject and message are the e-mail texts rendered for " + P + r" and the attempt")
def texts(context, name):
    value = context.mail["value"]
    subject, paragraphs = rendered(context, name, context.attempt["finishedAt"])
    assert value["subject"] == subject, f"subject {value['subject']!r}, expected {subject!r}"
    got = [words(x) for x in re.split(r"\n\s*\n", value["message"].strip())]
    want = [words(x) for x in paragraphs]
    assert got == want, "message differs:\n" + value["message"] + "\n--- expected ---\n" + "\n\n".join(paragraphs)
    assert context.attempt["id"] in re.split(r"\n\s*\n", value["message"].strip())[-1]
    assert not re.search(r"\{\w+\}", value["subject"] + value["message"]), "a placeholder is left unfilled"


@then(r"the subject holds no line break and the organization adds no line to the message")
def no_injection(context):
    value = context.mail["value"]
    assert "\r" not in value["subject"] and "\n" not in value["subject"], repr(value["subject"])
    assert "\r" not in value["message"], "carriage return in the message"
    paragraphs = re.split(r"\n\n", value["message"].strip())
    assert len(paragraphs) == len(PARAGRAPHS), f"{len(paragraphs)} paragraphs"
    for line in value["message"].split("\n"):
        assert not line.startswith("Bcc:"), "the organization started a new line"
    assert set(value) <= {"channel", "to", "subject", "message", "cc"} and not value.get("cc")
    assert not [h for h in context.mail["headers"] if h.lower() == "bcc"], "extra header"


@then(r"the message carries the id of the attempt")
def carries_id(context):
    assert context.attempt["id"] in context.mail["value"]["message"], context.mail["raw"][:400]


@then(r'the message names the date "(?P<date>[^"]+)"')
def names_date(context, date):
    assert date in context.mail["value"]["message"], context.mail["value"]["message"][:300]


@then(r"the message has the Kafka headers eventId, correlationId and traceparent")
def headers(context):
    h = context.mail["headers"]
    assert re.fullmatch(helpers.UUID_RE, h.get("eventId", "")), f"headers: {h}"
    assert h.get("correlationId"), f"headers: {h}"
    assert re.fullmatch(r"00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}", h.get("traceparent", "")), f"headers: {h}"


@step(r'every copy of the message carries the id of the attempt')
def copies(context):
    p = participant(context, context.subject_of_resp)
    for m in notifications.about(p.id):
        assert context.attempt["id"] in m["raw"]
    ids = {m["headers"].get("eventId") for m in notifications.about(p.id)}
    assert len(ids) == 1, f"copies carry different event ids: {ids}"


@then(r"reading the attempt shows notification SENT within (?P<s>\d+) seconds")
def sent(context, s):
    p = participant(context, context.subject_of_resp)
    aid = context.attempt["id"]

    def check():
        r = helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{aid}", user="operator1", keep=False)
        return r.status_code == 200 and r.json()["notification"] == "SENT"
    helpers.wait_until(check, int(s), "notification SENT on the attempt")


use_step_matcher("parse")
