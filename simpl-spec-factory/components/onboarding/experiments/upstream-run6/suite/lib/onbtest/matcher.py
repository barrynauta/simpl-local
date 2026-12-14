"""Step matcher of the suite: like behave's 'parse', but a quoted parameter "{x}" never spans a quote.
Without this, '"{user}" has a request "{alias}"' would also match '... "A" for "CONSUMER"'."""
import re

from behave import matchers

QUOTED = re.compile(r'"\{([A-Za-z_][A-Za-z0-9_]*)\}"')


def _quoted(text):
    return text


_quoted.pattern = r'[^"]*'


class QuotedParseMatcher(matchers.ParseMatcher):
    custom_types = {"Q": _quoted}

    def __init__(self, func, pattern, step_type=None):
        super().__init__(func, QUOTED.sub(r'"{\1:Q}"', pattern), step_type)


matchers.matcher_mapping["quoted"] = QuotedParseMatcher
