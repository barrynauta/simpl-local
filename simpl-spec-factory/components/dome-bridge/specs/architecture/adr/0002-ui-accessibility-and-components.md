# ADR 0002: the user interface meets WCAG 2.1 AA and reuses participant-fe-components

- Status: accepted, 22 Dec 2026 (step 4, U17; Barry)
- Adds: STD-16 to the baseline

Traces to: DOME-8, DOME-20, DOME-21, DOME-22, DOME-23

## Context

The screens of step 4 need a user interface and accessibility standard, and the baseline held none. A standard may not be used silently. Step 2 names participant-fe-components only for the Governance Authority UI. The rule NFR-10 of this process ([RULES.md](../RULES.md)) asks for WCAG 2.1 level AA, as EN 301 549 does for public services in the EU.

## Options

- Keep the baseline without such an entry: the patterns of step 4 would rest on no approved standard.
- Adopt WCAG 2.1 AA and participant-fe-components (chosen).

## Decision

The new and changed screens meet WCAG 2.1 level AA, with label in name (2.5.3). The Governance Authority UI screens are built with participant-fe-components.

## Consequences

Pattern P6 of step 4 applies this entry. Steps 5 and 6 build and test against it. The Catalogue Client Application keeps its own components.
