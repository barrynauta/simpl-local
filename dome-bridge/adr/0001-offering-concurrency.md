# ADR 0001: offering changes use no ETag or If-Match

- Status: accepted, 22 Dec 2026 (step 2, V16; Barry)
- Exempts: STD-04, the conditional requests, for the offering operations of I6 only

Traces to: DOME-R18, DOME-R19, DOME-R20, AD-07, I6

## Context

STD-04 asks for conditional requests (ETag, If-Match) for concurrent changes. The offering operations have a single caller.

## Decision

Offerings are exempt: one service account, that of the GA AI services, owns them, and the AI service version is the key. A change during PUBLISHING or ALIGNING answers 409 invalidState and the AI services retry.

## Consequences

The configurations and the onboarding keep ETag and If-Match.
