# SIMPL-6248: [API] Automatic rejection of stale onboarding requests
- Status: DevTeam PBI is ready for Implementation check
- Type: Story
- Created: 2024-10-16, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6248 (collected 2026-12-02)

## Description and acceptance criteria

**As a**

Dataspace governance authority

**I want** to

run a background service to identify onboarding requests in the state "IN PROGRESS" (see the [onboarding request state machine](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine)) that have an expiration timeframe (see `OnboardingRequest` entity in [https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+request)] set and have received no updates from the applicant dataspace participant before the expiration.

**So that**

Stale onboarding requests are automatically rejected without requiring an action by the NOTARY

Acceptance Criteria\
# The background service runs periodically (configurable frequency via cron expression) and detects all the onboarding requests that are in the IN PROGRESS state and where no state changes have been registered before the expired timeframe.The expiration time is calculated by adding the onboarding request expiration_timeframe (expressed in seconds) to the time of the last state change of the onboarding request (see SIMPL-6273).\
# Onboarding requests that meet the criteria are automatically transitioned to the REJECTED state.\
# The background service adds a rejection cause (SIMPL-4697) informing that the onboarding request has been closed due to inactivity.\
# The system must prevent concurrent executions of the same job in a clustered environment.\
# If a batch job fails, the system logs an ERROR-level message containing details about the error.
