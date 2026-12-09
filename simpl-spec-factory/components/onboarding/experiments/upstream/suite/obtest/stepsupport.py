"""Helpers shared by the step modules (kept out of the step files so no step module imports
another one, which would register its steps twice)."""
from .resolve import resolve


def R(context, text):
    return resolve(context.vars, text)


def who(context, user):
    """Maps a scenario alias (for example a throw-away user) to the real user name."""
    user = R(context, user.strip())
    return context.users.get(user, user)
