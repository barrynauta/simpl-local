"""Shared helpers and the steps that set up the caller and send requests."""
import json
import re
import threading
import time
import uuid

from behave import step, given, when, then, register_type, use_step_matcher
import parse

from harness import api, config, tokens, world as W
from harness.ctxlib import resolve, part, publish_all, current_token, mark, send, valid_reason, store_attempt, offboard, attempt


@parse.with_pattern(r'[^"]*')
def parse_q(text):
    return text


@parse.with_pattern(r"[^']*")
def parse_sq(text):
    return text


@parse.with_pattern(r"[A-Z]+")
def parse_method(text):
    return text


@parse.with_pattern(r"\S+")
def parse_path(text):
    return text


@parse.with_pattern(r"[A-Za-z0-9_,|-]+")
def parse_tok(text):
    return text


@parse.with_pattern(r'-?\d+|true|false|\[\]|"[^"]*"')
def parse_js(text):
    return text


register_type(js=parse_js, q=parse_q, sq=parse_sq, method=parse_method, path=parse_path, tok=parse_tok)


# ---------------------------------------------------------------------------------------------- caller
@given('I am authenticated as "{user:q}"')
def step_user(ctx, user):
    ctx.token_mode = ("user", user)
    ctx.user = user


@given("I send no token")
def step_no_token(ctx):
    ctx.token_mode = ("none",)


@given('I use a token of client "{client:q}" for "{user:q}"')
def step_client_token(ctx, client, user):
    url = config.TOKEN_URL
    ctx.token_mode = ("client", user, client, url)


@given('I use a token of the short-lived client for "{user:q}" that expired 2 seconds ago')
def step_expired(ctx, user):
    tok = tokens.fetch(user, client=config.SHORT_TOKEN_CLIENT, use_cache=False)
    exp = tokens.decode(tok)["exp"]
    time.sleep(max(0, exp + 2 - time.time()))
    ctx.token_mode = ("raw", tok)


@given('I use a token of "{user:q}" with a tampered signature')
def step_tamper(ctx, user):
    ctx.token_mode = ("raw", tokens.tamper_signature(tokens.fetch(user)))


@given('I use a token for "{user:q}" from another issuer')
def step_other_issuer(ctx, user):
    ctx.token_mode = ("raw", tokens.fetch(user, token_url=config.OTHER_ISSUER_TOKEN_URL))


@given('I use a token for "{user:q}" with another audience')
def step_other_aud(ctx, user):
    ctx.token_mode = ("raw", tokens.fetch(user, client=config.OTHER_AUDIENCE_CLIENT))


@step('I send the header "{name:q}" with value "{value:q}"')
def step_header(ctx, name, value):
    ctx.extra_headers[name] = resolve(ctx, value)


@given("I use the second backend with the short forced-request expiry")
def step_short_base(ctx):
    ctx.base = "short"


@given("I use the backend whose store is unreachable")
def step_store_down_base(ctx):
    ctx.base = "storedown"


# ---------------------------------------------------------------------------------------------- generic requests
@when("I send {method:method} {path:path}")
def step_send(ctx, method, path):
    send(ctx, method, path)
    store_attempt(ctx, ctx.resp)


@when("I send {method:method} {path:path} with JSON '{body:sq}'")
def step_send_json(ctx, method, path, body):
    send(ctx, method, path, body=resolve(ctx, body), content_type="application/json")
    store_attempt(ctx, ctx.resp)


@when('I send {method:method} {path:path} with body \'{body:sq}\' and content type "{ct:q}"')
def step_send_raw(ctx, method, path, body, ct):
    send(ctx, method, path, body=resolve(ctx, body), content_type=ct)


@when("I send {method:method} {path:path} with a JSON null body")
def step_send_null(ctx, method, path):
    send(ctx, method, path, body="null", content_type="application/json")


@when("I send {method:method} {path:path} with a reason of {n:d} characters")
def step_send_long(ctx, method, path, n):
    send(ctx, method, path, json_body={"reason": "x" * n})


@when("I send {method:method} {path:path} with a padding body of {n:d} bytes")
def step_send_pad(ctx, method, path, n):
    pad = '{"reason": "' + ("y" * n) + '"}'
    send(ctx, method, path, body=pad, content_type="application/json")


@when("I send {method:method} {path:path} with a multipart content type without boundary")
def step_send_multipart(ctx, method, path):
    send(ctx, method, path, body="--x\r\nContent-Disposition: form-data; name=a\r\n\r\nb\r\n", content_type="multipart/form-data")


@when('I send {method:method} {path:path} with a valid reason and header "{name:q}" set to "{value:q}"')
def step_send_valid_hdr(ctx, method, path, name, value):
    send(ctx, method, path, json_body={"reason": valid_reason(ctx)}, headers={name: value})


@when('I send {method:method} {path:path} with a valid reason')
def step_send_valid(ctx, method, path):
    send(ctx, method, path, json_body={"reason": valid_reason(ctx)})
    store_attempt(ctx, ctx.resp)


@when("I send the raw URL {url:path}")
def step_raw_url(ctx, url):
    publish_all(ctx)
    ctx.resp = api.send("GET", None, token=current_token(ctx), headers=ctx.extra_headers, raw_url=api.BASES[ctx.base] + resolve(ctx, url))


@when("I send {method:method} {path:path} with a valid reason for another participant")
def step_send_other(ctx, method, path):
    send(ctx, method, path, json_body={"reason": valid_reason(ctx)})


@given('I use a bad token of kind "{kind:q}"')
def step_bad_token(ctx, kind):
    if kind == "expired":
        tok = tokens.fetch("operator1", client=config.SHORT_TOKEN_CLIENT, use_cache=False)
        exp = tokens.decode(tok)["exp"]
        time.sleep(max(0, exp + 2 - time.time()))
        ctx.token_mode = ("raw", tok)
    elif kind == "tampered signature":
        ctx.token_mode = ("raw", tokens.tamper_signature(tokens.fetch("operator1")))
    elif kind == "other issuer":
        ctx.token_mode = ("raw", tokens.fetch("operator1", token_url=config.OTHER_ISSUER_TOKEN_URL))
    elif kind == "other audience":
        ctx.token_mode = ("raw", tokens.fetch("operator1", client=config.OTHER_AUDIENCE_CLIENT))
    elif kind == "not a token":
        ctx.token_mode = ("raw", "this-is-not-a-jwt")
    else:
        raise AssertionError("unknown bad token kind %r" % kind)


@when("I off-board {name:w}")
def step_offboard(ctx, name):
    offboard(ctx, name)


@when('I off-board {name:w} with reason "{reason:q}"')
def step_offboard_reason(ctx, name, reason):
    offboard(ctx, name, reason=resolve(ctx, reason))


@when("I off-board {name:w} again")
def step_offboard_again(ctx, name):
    offboard(ctx, name)


@when('"{user:q}" off-boards {name:w}')
def step_offboard_user(ctx, user, name):
    offboard(ctx, name, user=user)


@step("I use the main backend")
def step_main_base(ctx):
    ctx.base = "main"
