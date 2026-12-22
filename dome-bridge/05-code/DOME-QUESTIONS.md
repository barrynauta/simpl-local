---
title: DOME Marketplace Bridge, questions for the DOME initiative
description: Draft of the open questions for the DOME initiative that the factory gate of 22 Dec 2026 could only close with a stub assumption.
date: 2026-12-22
status: draft, not sent
---

# Questions for the DOME initiative (draft, not sent)

The Simpl-Open DOME Marketplace Bridge publishes AI services of a data space as TMF620 product offerings in DOME and searches DOME on behalf of data space participants. To build and test it, we made five assumptions about DOME. We would like to check them with you.

1. **Token interface (O5).** Which token endpoint and grant does DOME offer for the machine credential of a data space, to create and change offerings? We now assume OAuth2 client credentials with client id and secret, and a bearer token on each write.
2. **External reference (O6).** In which productOffering attribute may we keep our own stable reference (data space and AI service id), so that we can find an offering again before we retry a create? We now use a custom attribute `simplExternalReference` with the value `<dataSpaceId>:<aiServiceId>`.
3. **Search matching.** How does GET /productOffering combine and match text parameters (any or all, exact or partial, case)? We now assume: the text is matched as "contains", case-insensitive, on name, description, category name and product specification name, any of them; other filters are equality, combined with AND.
4. **Provider contact points (A18).** Where in a productOffering does DOME keep the provider's contact points (mail, website)? We now assume an array `providerContacts` on the offering.
5. **Onboarding requests (O4).** Does DOME offer an interface to receive a data space's onboarding request, corrections and withdrawal? We now assume the Federation Manager sends these outside the Bridge and records DOME's decision by hand.

Also open from earlier: O3, whether read access to the DOME catalogue stays open without credentials.

Kind regards,
Barry
