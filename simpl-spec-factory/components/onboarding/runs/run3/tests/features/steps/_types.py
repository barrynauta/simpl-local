"""Parse types shared by every step module: quoted values never contain a quote, user
names are words (an alias such as 'applicant1' or 'an anonymous caller')."""
import parse
from behave import register_type


@parse.with_pattern(r'[^"]*')
def _quoted(text):
    return text


@parse.with_pattern(r"[A-Za-z][A-Za-z0-9_\- ]*?")
def _user(text):
    return text


register_type(Q=_quoted, U=_user)
