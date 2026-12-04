"""Shared support library for the Onboarding black-box test suite.

Everything here talks to the component and its environment over HTTP only
(API, Keycloak token endpoint, WireMock admin API, Mailpit API). The one
exception is the business log reader (support.logs), which runs a
configurable shell command to read the container's stdout (decision D29).
"""
