"""Custom step parameter types: Q = a quoted value (no quotes inside), W = an HTTP method."""
import parse
from behave import register_type


@parse.with_pattern(r'[^"]*')
def _quoted(text):
    return text


@parse.with_pattern(r"[A-Z]+")
def _word(text):
    return text


register_type(Q=_quoted, W=_word)
