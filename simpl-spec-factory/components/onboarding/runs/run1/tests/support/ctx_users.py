"""Resolves scenario user aliases (throwaway users) to user names."""


def user_name(context, user):
    return context.vars.get("users", {}).get(user, user)
