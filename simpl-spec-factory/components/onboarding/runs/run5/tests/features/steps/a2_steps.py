"""Steps added for area A2 (lifecycle, evaluation, mail, jobs, eIDAS on requests, identity attributes)."""
from behave import step

from _shared import R, field
from onb import domain


@step('the request "{name:Q}" field "{path:Q}" is absent or null')
def req_field_absent_or_null(context, name, path):
    req = domain.read_request(context, R(context, name))
    try:
        value = field(req, R(context, path))
    except KeyError:
        return
    assert value is None, f"{path} is set: {value!r}"
