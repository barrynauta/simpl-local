"""Reference data steps: the status list and its labels (D28, D36: setLabel is built)."""
from behave import step

from _shared import R, last
from onb import domain
from onb.http import call


def _status_item(context, value):
    items = last(context).json
    assert isinstance(items, list), f"the response is not a list: {last(context).text[:300]}"
    for item in items:
        if isinstance(item, dict) and item.get("value") == value:
            return item
    raise AssertionError(f"no status with value {value} in {items}")


@step('the status list has the status "{value:Q}" with the label "{label:Q}" ignoring case')
def status_label(context, value, label):
    item = _status_item(context, R(context, value))
    got = str(item.get("label", ""))
    assert got.strip().lower() == R(context, label).strip().lower(), f"label of {value} is {got!r}"


@step('I save the id of the status "{value:Q}" as "{name:Q}"')
def save_status_id(context, value, name):
    item = _status_item(context, R(context, value))
    context.saved[R(context, name)] = {"id": item["id"], "label": item.get("label"), "value": item.get("value")}


@step('the label of the status "{value:Q}" is restored after the scenario')
def restore_label_later(context, value):
    value = R(context, value)
    resp = domain.ok(call("notary1", "GET", "/v1/onboardingStatus"), 200)
    item = next(i for i in resp.json if i.get("value") == value)
    status_id, label = item["id"], item.get("label")

    def restore():
        back = call("manager1", "PATCH", f"/v1/onboardingStatus/{status_id}", params={"label": label})
        assert back.status in (200, 204), f"label restore failed: {back.status} {back.text[:200]}"
        check = call("notary1", "GET", "/v1/onboardingStatus")
        now = next(i for i in check.json if i.get("value") == value)
        assert now.get("label") == label, f"label of {value} is {now.get('label')!r}, not back to {label!r}"

    context.add_cleanup(restore)


@step('{user:U} sets the label of the status "{value:Q}" to "{label:Q}"')
def set_label(context, user, value, label):
    value = R(context, value)
    resp = domain.ok(call("notary1", "GET", "/v1/onboardingStatus"), 200)
    item = next(i for i in resp.json if i.get("value") == value)
    context.response = call(user, "PATCH", f"/v1/onboardingStatus/{item['id']}", params={"label": R(context, label)})
