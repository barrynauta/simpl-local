# SIMPL-5193: [API] Applicant dataspace participant adds document
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-24, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5193 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site with a not yet approved or rejected onboarding request

**I want** to

via an API, add the documents requested by the Governance Authority to my onboarding request

**So that**

I can fulfil the request from the Dataspace Governance Authority

Acceptance Criteria:\
# Given that I am a user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site with a not yet approved or rejected onboarding request,\
# I should be able to send a POST request to the `/onboarding-request/{id}/document` endpoint with a valid payload to submit the documents related to an onboarding request.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a payload that is not a valid JSON object, I should receive an error response (400 Bad Request) with a message indicating that the payload is malformed.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a document object, for each document, I should be able to specify the `mimeType` field, and the `content` field, which is the actual document content to be uploaded.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a document object that is missing the `mimeType` field, I should receive an error response (400 Bad Request) with a message indicating that the `mimeType` field is required.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a document object that is missing the `content` field, I should receive an error response (400 Bad Request) with a message indicating that the `content` field is required.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a document object that has an invalid `mimeType` value (not following RFC6838), I should receive an error response (400 Bad Request) with a message indicating that the `mimeType` value is invalid.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint with a document object that has a `content` field that does not match the specified `mimeType` (e.g. uploading a PDF file with a `mimeType` of `image/jpeg`), I should receive an error response (400 Bad Request) with a message indicating that the document content does not match the specified mime type.\
# Given that I successfully send a request to the `/onboarding-request/{id}/document` endpoint to submit a document, when I retrieve the onboarding request information, I should see that the document has been added to the onboarding request.\
# Given that I send a request to the `/onboarding-request/{id}/document` endpoint to re-upload a document that has already been uploaded, I should be able to complete this action.\
# Given that I try to send a request to the `/onboarding-request/{id}/document` endpoint to submit a document for an onboarding request that is not related to my user, I should receive an error response (403 Forbidden) with a message indicating that I do not have permission to upload documents for this onboarding request.
