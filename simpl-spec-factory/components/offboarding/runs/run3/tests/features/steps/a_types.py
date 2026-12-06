from behave import register_type
import parse


@parse.with_pattern(r"[\w-]+")
def parse_word(text):
    return text


register_type(W=parse_word)
