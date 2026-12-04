"""Step 60: the concrete browser steps of every @ui scenario, by criterion tag.

tools/ui_apply.py writes these steps into the features/ui_SIMPL-*.feature files in
place of the placeholder steps of step 40; tags, titles and criterion comments stay.
MANUAL lists the scenarios that cannot be automated, with the reason (COVERAGE.md).
Only texts from the criteria and decisions are used to find elements."""

LOGIN_T = 'Given "manager1" is logged in to the onboarding UI'

# A fresh lifecycle template (APPLICATION_PROVIDER, D21 data override) with Document A.
LIFE = 'Given an onboarding procedure template exists for "APPLICATION_PROVIDER"'
LIFE_NODOC = '''Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
  | name | mandatory |'''
LIFE_EIDAS = '''Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents
  | name           | mandatory | mime             | type   |
  | Document A     | true      | application/pdf  | UPLOAD |
  | eIDAS Document | false     | application/json | EIDAS  |'''
OPEN_LIFE = 'When the user opens the onboarding procedure of "Application Provider"'

# Rules tab scenarios shared by presence (SIMPL-10511) and content (SIMPL-7923) checks.
def _rules(kind, kind_label, extra_fields, setup_rule, new_rule_fill):
    return {
        "AC1": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
Then the page shows "No rules have been created"''',
        "AC2": f'''{LIFE}
And {setup_rule}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
Then the page shows "listed-{{RID}}"''',
        "AC3": f'''{LIFE_NODOC}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
Then the page shows text matching "(no|cannot|can't|can not).{{0,40}}rules?.{{0,80}}documents?|documents?.{{0,80}}(before|first).{{0,40}}rules?"
And the page does not show the control "Edit Rules"''',
        "AC4": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
Then the page shows the control "Edit Rules"''',
        "AC5": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user clicks "Add Rules"
Then the page shows the control "{kind_label}"''',
        "AC6": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user clicks "Add Rules"
And the user clicks "{kind_label}"
Then the page shows the fields "Rule Name, Rule Description, Document, Enabled, Required, Autoapprove{extra_fields}"''',
        "AC7": f'''{LIFE}
And {setup_rule}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
Then the field "Rule Name" is editable
And the field "Rule Description" is editable
And the field "Document" is editable
And the page does not show the field "Rule type"''',
        "AC8": f'''{LIFE}
And {setup_rule}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user fills the first "Rule Description" field with "Updated {{RID}}"
And the user clicks "Add Rules"
And the user clicks "{kind_label}"
And the user fills the last "Rule Name" field with "new-{{RID}}"
And the user fills the last "Rule Description" field with "New rule {{RID}}"
And the user selects "Document A" in the last "Document" field
And the user fills the last "Valid From" field with "2026-01-01T00:00"
{new_rule_fill}And the user clicks "Save Changes"
Then the template for "APPLICATION_PROVIDER" has a rule whose name starts with "new-{{RID}}"
And the template for "APPLICATION_PROVIDER" has a rule with the description "Updated {{RID}}"''',
    }


S = {}

for ac, text in _rules("presence", "Presence check", "",
                       'the template for "APPLICATION_PROVIDER" has an active presence check rule "listed" on "Document A" with required true and auto approval false',
                       "").items():
    S["SIMPL-10511_" + ac] = text
for ac, text in _rules("content", "Content check", ", endpoint",
                       'the template for "APPLICATION_PROVIDER" has an active content check rule "listed" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"',
                       'And the user fills the last "endpoint" field with "{VALIDATION:new}"\n').items():
    S["SIMPL-7923_" + ac] = text

# ---------------------------------------------------------------- composite rules (SIMPL-8500)
COMP = 'And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"'
COMP_EDIT = f'''{LIFE}
{COMP}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"'''
S.update({
    "SIMPL-8500_AC1": f'''{LIFE}
{COMP}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
Then the page shows "comp-{{RID}}"
When the user clicks "comp-{{RID}}"
Then the page shows "comp-c0-{{RID}}"
And the page shows "comp-c1-{{RID}}"''',
    "SIMPL-8500_AC2": f'''{LIFE}
{COMP}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "comp-{{RID}}"
Then the page shows "Rule comp-{{RID}}"
And the page shows "comp-c0-{{RID}}"
And the page shows "comp-c1-{{RID}}"''',
    "SIMPL-8500_AC3": f'''{COMP_EDIT}
Then the field "Rule Name" holds "comp-{{RID}}"
And the field "Rule Name" is editable
And the field "Rule Description" is editable
And the field "Enabled" is editable
And the field "Required" is editable
And the field "Autoapprove" is editable''',
    "SIMPL-8500_AC5": f'''{COMP_EDIT}
And the user clicks "Add child rule" when it is shown
Then the section of "Add child rule" shows "Presence check"
And the section of "Add child rule" shows "Content check"
And the section of "Add child rule" shows "Composite"''',
    "SIMPL-8500_AC6": f'''{COMP_EDIT}
And the user clicks the trash icon of "comp-c0-{{RID}}"
Then a confirmation dialog is shown''',
    "SIMPL-8500_AC7": f'''{COMP_EDIT}
And the user fills the last "Rule Name" field with ""
Then a field of the page is marked invalid
And the page shows the control "Save Changes" disabled''',
    "SIMPL-8500_AC8": f'''{LIFE}
And the template for "APPLICATION_PROVIDER" has a composite rule "mixed" with a presence check child and a content check child on "Document A"
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user fills the last "endpoint" field with ""
Then a field of the page is marked invalid
And the page shows the control "Save Changes" disabled''',
    "SIMPL-8500_AC9": f'''{COMP_EDIT}
And the user fills the first "Rule Name" field with ""
Then a field of the page is marked invalid
And the page shows the control "Save Changes" disabled''',
    "SIMPL-8500_AC11": f'''{COMP_EDIT}
And the user fills the first "Rule Description" field with "Saved {{RID}}"
And the user clicks "Save Changes"
Then the page shows the control "Edit Rules"
And the template for "APPLICATION_PROVIDER" has a rule with the description "Saved {{RID}}"''',
    "SIMPL-8500_AC12": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user clicks "Add Rules"
And the user clicks "Composite"
Then the page shows the fields "Rule Name, Rule Description, Enabled, Required, Autoapprove"''',
})

# ---------------------------------------------------------------- notary: additional documents (SIMPL-13256, 4649)
REVIEW_R = '''Given the onboarding procedure template for "CONSUMER" has the standard configuration
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"'''
EXTRA = 'And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"'
S.update({
    "SIMPL-13256_AC1": f'''{REVIEW_R}
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
And the user clicks "additional document"
Then the dialog shows text matching "request (review|revision).{{0,80}}upload|upload.{{0,80}}request (review|revision)"''',
    "SIMPL-13256_AC2": f'''{REVIEW_R}
{EXTRA}
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
Then the document "Extra {{RID}}" shows text matching "request (review|revision).{{0,80}}upload|upload.{{0,80}}request (review|revision)"''',
    "SIMPL-13256_AC3": f'''{REVIEW_R}
{EXTRA}
And the NOTARY has requested a revision
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
Then the document "Extra {{RID}}" shows text matching "not (yet )?(been )?uploaded"''',
    "SIMPL-13257_AC1": f'''{REVIEW_R}
{EXTRA}
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Extra {{RID}}"
And the page shows text matching "after.{{0,60}}review|review.{{0,60}}(complete|finish)"
And the document "Extra {{RID}}" cannot be uploaded''',
    "SIMPL-13257_AC2": f'''{REVIEW_R}
{EXTRA}
And the NOTARY has requested a revision
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Additional documents requested"
And the page shows the request status "In progress"
And the document "Extra {{RID}}" has an enabled file input''',
    "SIMPL-4649_AC1": f'''{REVIEW_R}
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
And the user clicks "additional document"
Then a confirmation dialog is shown
And the dialog shows text matching "description"''',
    "SIMPL-4649_AC2": f'''{REVIEW_R}
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
And the user clicks "additional document"
And the user fills "Description" in the dialog with "Extra {{RID}}"
And the user selects "application/pdf" in "MIME type"
And the user confirms the dialog
Then the onboarding request "R" has a document requested with the description "Extra {{RID}}"
And the onboarding request status is "IN_REVIEW"''',
    "SIMPL-4649_AC3": f'''{REVIEW_R}
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
And the user clicks "additional document"
Then the dialog does not let the user confirm''',
    "SIMPL-4649_AC4": f'''{REVIEW_R}
{EXTRA}
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Additional documents requested"
And the page shows the request status "In review"''',
})

# ---------------------------------------------------------------- application instructions (SIMPL-18234, 18329)
NO_LIFE = 'Given no onboarding procedure template exists for "APPLICATION_PROVIDER"'
S.update({
    "SIMPL-18234_AC1": f'''{NO_LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Define Onboarding Procedure"
Then the field "Application instructions" is a multi-line text field
And the field "Application instructions" is optional''',
    "SIMPL-18234_AC2": f'''{NO_LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Define Onboarding Procedure"
And the user fills "Expiration timeframe" with "10"
And the user selects "Day" in "unit"
And the user fills "Application instructions" with "First line {{RID}}\\nSecond line"
And the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" has the application instructions "First line {{RID}}\\nSecond line"''',
    "SIMPL-18234_AC3": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Edit"
Then the field "Application instructions" is a multi-line text field
And the field "Application instructions" is optional''',
    "SIMPL-18234_AC4": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Edit"
And the user fills "Application instructions" with "Updated line {{RID}}\\nSecond line"
And the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" has the application instructions "Updated line {{RID}}\\nSecond line"''',
    "SIMPL-18234_AC5": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
Then the page shows "Make sure the application instructions info accurately explains the required documents and rules defined in this section."''',
    "SIMPL-18234_AC6": f'''Given the onboarding procedure template for "CONSUMER" has the application instructions "Read the statutes {{RID}}"
And {LOGIN_T[6:]}
When the user opens the onboarding procedure of "Consumer"
Then the page shows "Read the statutes {{RID}}"''',
    "SIMPL-18329_AC1": '''Given the onboarding procedure template for "CONSUMER" has the standard configuration
And the onboarding procedure template for "CONSUMER" has the application instructions "Bring the statutes {RID}"
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Bring the statutes {RID}"''',
    "SIMPL-18911_AC1": f'''{LIFE}
And the template for "APPLICATION_PROVIDER" has an active presence check rule "linked" on "Document A" with required true and auto approval false
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Documents"
And the user clicks "Edit Documents"
And the user clicks the trash icon of "Document A"
And the user clicks "Save Changes" when it is shown
Then the page shows text matching "rules?.{{0,60}}(cannot|can't|can not) be (deleted|removed)|(cannot|can't|can not) be (deleted|removed).{{0,80}}rules?"
And the template for "APPLICATION_PROVIDER" exists with the document template "Document A"''',
})

# ---------------------------------------------------------------- eIDAS, applicant (SIMPL-20243)
EIDAS_REQ = '''Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
And "{user}" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"'''
S.update({
    "SIMPL-20243_AC1": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "eIDAS Document"''',
    "SIMPL-20243_AC2": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "eIDAS Document"
And the page shows the control "Retrieve My eIDAS Data" enabled''',
    "SIMPL-20243_AC3": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Retrieve My eIDAS Data"
Then the page shows the control "View My eIDAS Data"''',
    "SIMPL-20243_AC4": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "View My eIDAS Data"
Then the dialog shows the eIDAS attribute values of the document "eIDAS Document"''',
    "SIMPL-20243_AC5": EIDAS_REQ.format(user="applicant1") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "eIDAS Document"
And the page shows "Only users authenticated via eIDAS can upload this document."''',
    "SIMPL-20243_AC6": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the API call "POST /v1/onboardingRequests/*/documents/*/eidasAttributes" fails with status 500
And the user clicks "Retrieve My eIDAS Data"
Then the page shows text matching "error|failed|went wrong|try again"''',
    "SIMPL-20243_AC7": EIDAS_REQ.format(user="eidas1") + '''
And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
And "eidas1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the API call "GET /v1/onboardingRequests/*/documents/*/eidasAttributes" fails with status 500
And the user clicks "View My eIDAS Data"
Then the page shows text matching "error|failed|went wrong|try again"''',
})

# ---------------------------------------------------------------- eIDAS rules and documents (SIMPL-20250, 20516, 20517)
RULES_EDIT_ADD = f'''{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user clicks "Add Rules"'''
DOCS_EDIT_ADD = f'''{OPEN_LIFE}
And the user clicks "Documents"
And the user clicks "Edit Documents"
And the user clicks "Add Documents"'''
S.update({
    "SIMPL-20250_AC1": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
Then the page shows the control "eIDAS rule"''',
    "SIMPL-20250_AC2": f'''{LIFE}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
Then the menu item "eIDAS rule" is disabled
And the page shows "Please create an eIDAS document template to enable eIDAS rules"''',
    "SIMPL-20250_AC3": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
Then the menu item "eIDAS rule" is enabled''',
    "SIMPL-20250_AC4": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
And the user clicks "eIDAS rule"
Then the page shows the fields "Rule Name, Rule Description, Document, Valid From, Valid To"
And the field "Rule Name" is required
And the field "Rule Description" is required
And the field "Valid From" is required
And the field "Valid To" is optional
And the select "Document" shows "eIDAS Document" selected''',
    "SIMPL-20250_AC5": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
And the user clicks "eIDAS rule"
And the user fills "Rule Name" with "eidas-{{RID}}"
And the user fills "Rule Description" with "eIDAS rule {{RID}}"
And the user fills "Valid From" with "2026-01-01T00:00"
And the user picks the first option in every empty select
Then the page shows the control "Save Changes" enabled''',
    "SIMPL-20250_AC6": f'''{LIFE_EIDAS}
And the template for "APPLICATION_PROVIDER" has an active eIDAS rule "eid" requiring an attribute that the eIDAS document has
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user fills "Rule Description" with "Changed {{RID}}"
Then the page shows the control "Save Changes" enabled''',
    "SIMPL-20250_AC7": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{RULES_EDIT_ADD}
And the user clicks "eIDAS rule"
And the user fills "Rule Name" with "eidas-{{RID}}"
And the user fills "Rule Description" with "eIDAS rule {{RID}}"
And the user fills "Valid From" with "2026-01-01T00:00"
And the user picks the first option in every empty select
And the user clicks "Save Changes"
Then the template for "APPLICATION_PROVIDER" has a rule whose name starts with "eidas-{{RID}}"''',
    "SIMPL-20250_AC8": f'''{LIFE_EIDAS}
And "manager1" is logged in to the eIDAS-off onboarding UI
{RULES_EDIT_ADD}
Then the page shows the control "Presence check"
And the page does not show the control "eIDAS rule"''',
    "SIMPL-20516_AC1": f'''{LIFE}
And {LOGIN_T[6:]}
{DOCS_EDIT_ADD}
Then the page shows the control "eIDAS document"''',
    "SIMPL-20516_AC2": f'''{LIFE}
And {LOGIN_T[6:]}
{DOCS_EDIT_ADD}
And the user clicks "eIDAS document"
Then the last "Document Name" field holds "eIDAS Document"
And the last "Document Description" field holds "eIDAS Document. Upload your eID identity"
And the last "Mandatory" field is not checked
And the last "Document Type" field shows "eIDAS" and is read-only''',
    "SIMPL-20516_AC3": f'''{LIFE_EIDAS}
And {LOGIN_T[6:]}
{DOCS_EDIT_ADD}
Then the menu item "eIDAS document" is disabled
And the page shows "Only one eIDAS document is allowed for each onboarding procedure template"''',
    "SIMPL-20516_AC4": f'''{LIFE}
And "manager1" is logged in to the eIDAS-off onboarding UI
{DOCS_EDIT_ADD}
Then the page shows the control "User Upload"
And the page does not show the control "eIDAS document"''',
    "SIMPL-20517_AC1": f'''{LIFE}
And {LOGIN_T[6:]}
{DOCS_EDIT_ADD}
Then the page shows the control "User Upload"''',
    "SIMPL-21599_AC1": '''Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
And "eidas1" has uploaded all mandatory documents
And "eidas1" has submitted the onboarding request
And the onboarding request status becomes "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
Then the page shows "eIDAS Document"
When the user clicks "View eIDAS Data"
Then the dialog shows the eIDAS attribute values of the document "eIDAS Document"''',
})

# ---------------------------------------------------------------- creation and landing (SIMPL-21608, 22676, 22684, 23302, 23304, 24271, 24286)
CREATE_FILL = '''When the user fills "Organisation name" with "UI Org {RID}"
And the user fills "contact email" with "ui-{RID}@example.org"
And the user selects "Consumer" in "Participant type"
And the user clicks "Submit"'''
STD = 'Given the onboarding procedure template for "CONSUMER" has the standard configuration'
S.update({
    "SIMPL-21608_AC3": f'''{STD}
And "eidas1" has no onboarding request
And "eidas1" is logged in to the onboarding UI
Then the page shows the request creation form
And the page shows the fields "Organisation name, contact email, Participant type"
And the page does not show the field "First name"
And the page does not show the field "Last name"''',
    "SIMPL-21608_AC4": f'''{STD}
And "eidas1" has no onboarding request
And "eidas1" has created an onboarding request "R" for "CONSUMER"
And "eidas1" is logged in to the onboarding UI
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-21608_AC7": f'''{STD}
And "eidas1" has no onboarding request
And "eidas1" is logged in to the onboarding UI
{CREATE_FILL}
Then the browser sent "POST" to a path ending in "/tier1/v2/onboardingRequests"
And the page shows the detail of the newest onboarding request of "eidas1"''',
    "SIMPL-22676_AC1": f'''{STD}
And "newuser2" has no onboarding request
And a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user logs in on the Keycloak page as "newuser2"
Then the user is back in the onboarding UI
And the page shows the request creation form''',
    "SIMPL-22676_AC2": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And "applicant1" has created an onboarding request "R2" for "CONSUMER"
And a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user logs in on the Keycloak page as "applicant1"
Then the user is back in the onboarding UI
And the page shows the list of onboarding requests with "R1"
And the table shows a row with "{{ORG:R2}}"
And the table shows the columns "Status, Organisation Name, Participant Type, Request Date, Last change date|Last update date, Actions"
And the page shows the field "Status"
And the page shows the field "Organisation name"
And the page shows a control matching "new onboarding request|create"''',
    "SIMPL-22676_AC3": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And "applicant1" has created an onboarding request "R2" for "CONSUMER"
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R1" from the Actions column
Then the page shows the detail of the onboarding request "R1"
And the address is "/onboarding/application/onboarding-requests/{{REQ:R1}}"''',
    "SIMPL-22676_AC4": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And "applicant1" has created an onboarding request "R2" for "CONSUMER"
And "applicant1" is logged in to the onboarding UI
When the user opens the path "/onboarding/application/additional-request"
Then the address is "/onboarding/application/onboarding-requests"
And the page shows the list of onboarding requests with "R1"''',
    "SIMPL-22676_AC5": f'''{STD}
And "applicant2" has created an onboarding request "OTHER" for "CONSUMER"
And "applicant1" is logged in to the onboarding UI
When the user opens the path "/onboarding/application/onboarding-requests/{{REQ:OTHER}}"
Then the page shows text matching "permission|access denied|not allowed|not authori[sz]ed"
And the page does not show "{{ORG:OTHER}}"''',
    "SIMPL-22676_AC6": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
{CREATE_FILL}
Then the page shows the detail of the newest onboarding request of "applicant1"''',
    "SIMPL-22684_AC9": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
Then the page shows the request creation form
And the page shows the control "Submit" disabled''',
    "SIMPL-22684_AC1": '''Given a visitor without a session opens the start page
Then the page shows the control "Access the onboarding portal"''',
    "SIMPL-22684_AC2": '''Given a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
Then the Keycloak login page is shown
And the page shows the field "Username or email"
And the page shows the control "Register"''',
    "SIMPL-22684_AC3": '''Given a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user clicks "Register"
Then the page shows the fields "Username, First name, Last name, Email, Password"''',
    "SIMPL-22684_AC5": f'''{STD}
And a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user registers a new account on the Keycloak page
Then the user is back in the onboarding UI
And the page shows the request creation form''',
    "SIMPL-22684_AC6": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
When the user logs out
And the user clicks "Access the onboarding portal"
And the user logs in on the Keycloak page as "newuser2"
Then the user is back in the onboarding UI
And the page shows the request creation form''',
    "SIMPL-22684_AC7": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
Then the page shows the fields "Organisation name, Participant type"''',
    "SIMPL-22684_AC8": f'''{STD}
And "newuser1" has no onboarding request
And "newuser1" is logged in to the onboarding UI
{CREATE_FILL}
Then the browser sent "POST" to a path ending in "/tier1/v2/onboardingRequests"
And the page shows the detail of the newest onboarding request of "newuser1"''',
    "SIMPL-23302_AC1": f'''{STD}
And "newuser2" has no onboarding request
And a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user logs in on the Keycloak page as "newuser2"
Then the page shows the request creation form
And the page shows the fields "Organisation name, Participant type"
And the page does not show the field "First name"
And the page does not show the field "Last name"
And the page does not show the field "Email"''',
    "SIMPL-23302_AC2": f'''{STD}
And "newuser1" has no onboarding request
And "newuser1" is logged in to the onboarding UI
{CREATE_FILL}
Then the page shows the detail of the newest onboarding request of "newuser1"
And the onboarding request "created-in-ui" names "newuser1" as its applicant''',
    "SIMPL-23304_AC1": '''Given a visitor without a session opens the start page
Then the page shows the control "Access the onboarding portal"
Given a visitor without a session opens the start page of the eIDAS-off UI
Then the page shows the control "Access the onboarding portal"''',
    "SIMPL-23304_AC2": '''Given a visitor without a session opens the start page
When the user opens the path "/onboarding/application/request"
Then the Keycloak login page is shown''',
    "SIMPL-23304_AC3": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" has created an onboarding request "R" for "CONSUMER"
And "applicant1" is logged in to the onboarding UI
When the user opens the path "/onboarding/application/request"
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-23304_AC4": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
When the user opens the path "/onboarding/application/request"
Then the page shows the request creation form''',
    "SIMPL-24271_AC1": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
Then the page shows the request creation form
And the field "Organisation name" holds ""
And the browser sent no request to a path ending in "/user/onboardingData"''',
    "SIMPL-24286_AC2": f'''{STD}
And no onboarding procedure template exists for "APPLICATION_PROVIDER"
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
Then the page shows the request creation form
And the select "Participant type" offers exactly the participant types that have an onboarding procedure template''',
    "SIMPL-24262_AC1": f'''{LIFE}
And the template for "APPLICATION_PROVIDER" has an active presence check rule "used" on "Document A" with required true and auto approval false
And the rule "used" has been run against an onboarding request of "APPLICATION_PROVIDER"
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Rules"
And the user clicks "Edit Rules"
And the user clicks the trash icon of "used-{{RID}}"
And the user confirms the dialog
And the user clicks "Save Changes" when it is shown
Then the page shows text matching "in use|is used|used by|been (run|used)"
And the template for "APPLICATION_PROVIDER" has a rule whose name starts with "used-{{RID}}"''',
})

# ---------------------------------------------------------------- notary list and detail (SIMPL-24268, 273 to 278, 31016)
TWO_A1 = f'''{STD}
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And "applicant1" has created an onboarding request "R2" for "CONSUMER"'''
S.update({
    "SIMPL-24268_AC1": f'''{TWO_A1}
And "notary1" is logged in to the onboarding UI
Then the table shows the columns "Organisation name"
When the user fills "Organisation name" with "{{ORG:R1}}"
Then every row of the table shows "{{ORG:R1}}"
And the table shows no row with "{{ORG:R2}}"''',
    "SIMPL-24268_AC2": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "{{ORG:R}}"''',
    "SIMPL-273_AC1": '''Given "notary1" is logged in to the onboarding UI
Then the table shows the columns "Status, Applicant email, Participant Type, Request Date"''',
    "SIMPL-273_AC2": '''Given "newuser2" has no onboarding request
And "notary1" is logged in to the onboarding UI
When the user fills "Applicant email" with "{EMAIL:newuser2}"
Then the table shows no row with "{EMAIL:newuser2}"
And the page shows text matching "no (onboarding )?requests"''',
    "SIMPL-274_AC1": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
Then the table shows the columns "Status, Applicant email, Participant Type, Request Date"''',
    "SIMPL-274_AC2": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{ORG:R}}"
Then the row of the onboarding request "R" shows "In progress"
And the row of the onboarding request "R" shows "{{EMAIL:applicant1}}"
And the row of the onboarding request "R" shows "Consumer"''',
    "SIMPL-274_AC3": f'''{STD}
And "applicant1" has 6 onboarding requests for "CONSUMER" named after the run
And "applicant2" has 6 onboarding requests for "CONSUMER" named after the run
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
Then the table shows 10 rows
When the user goes to the next page
Then the table shows 2 rows
And every row of the table shows "{{RID}}"''',
    "SIMPL-275_AC1": '''Given "notary1" is logged in to the onboarding UI
Then the page offers sorting by "Request Date"
And the page offers sorting by "Last update date"''',
    "SIMPL-275_AC2": f'''{STD}
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And 1 seconds have passed
And "applicant1" has created an onboarding request "R2" for "CONSUMER"
And 1 seconds have passed
And "applicant1" has created an onboarding request "R3" for "CONSUMER"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user sorts by "Request Date" ascending
Then the rows of the table are ordered by the column "Request Date" ascending
When the user sorts by "Last update date" ascending
Then the rows of the table are ordered by the column "Last update date" ascending''',
    "SIMPL-275_AC3": f'''{STD}
And "applicant1" has created an onboarding request "R1" for "CONSUMER"
And 1 seconds have passed
And "applicant1" has created an onboarding request "R2" for "CONSUMER"
And 1 seconds have passed
And "applicant1" has created an onboarding request "R3" for "CONSUMER"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user sorts by "Request Date" descending
Then the rows of the table are ordered by the column "Request Date" descending
When the user sorts by "Last update date" descending
Then the rows of the table are ordered by the column "Last update date" descending''',
    "SIMPL-275_AC4": f'''{STD}
And "applicant1" has 6 onboarding requests for "CONSUMER" named after the run
And "applicant2" has 6 onboarding requests for "CONSUMER" named after the run
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user sorts by "Request Date" ascending
Then the rows of the table are ordered by the column "Request Date" ascending
When the user goes to the next page
Then the rows of the table are ordered by the column "Request Date" ascending
And the order by "Request Date" ascending continues across the pages''',
    "SIMPL-276_AC1": '''Given "notary1" is logged in to the onboarding UI
Then the page shows the fields "Status, Applicant email, Organisation name"''',
    "SIMPL-276_AC2": f'''{STD}
And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user selects "In review" in "Status"
Then the table shows a row with "{{ORG:R2}}"
And every row of the table shows "In review"
And the table shows no row with "{{ORG:R1}}"''',
    "SIMPL-276_AC3": f'''{STD}
And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
And "applicant2" has an onboarding request "R2" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user fills "Applicant email" with "{{EMAIL:applicant2}}"
Then the table shows a row with "{{ORG:R2}}"
And every row of the table shows "{{EMAIL:applicant2}}"
And the table shows no row with "{{ORG:R1}}"''',
    "SIMPL-276_AC4": f'''{STD}
And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
And "applicant2" has an onboarding request "R3" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{RID}}"
And the user selects "In review" in "Status"
And the user fills "Applicant email" with "{{EMAIL:applicant1}}"
Then the table shows a row with "{{ORG:R2}}"
And the table shows 1 rows
And the table shows no row with "{{ORG:R1}}"
And the table shows no row with "{{ORG:R3}}"''',
    "SIMPL-277_AC1": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{ORG:R}}"
And the user clicks the row of the onboarding request "R"
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-277_AC2": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
When the user fills "Organisation name" with "{{ORG:R}}"
And the user clicks the row of the onboarding request "R"
Then the page shows the detail of the onboarding request "R"
And the page shows "{{EMAIL:applicant1}}"
And the page shows "contact-{{RID}}@example.org"''',
    "SIMPL-277_AC3": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "{{EMAIL:applicant1}}"
And the page shows "Consumer"
And the page shows text matching "Request date.{{0,5}}\\d"
And the page shows the request status "In progress"''',
    "SIMPL-278_AC1": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Approve" enabled
And the page shows the control "Reject" enabled''',
    "SIMPL-278_AC2": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Approve"
Then a confirmation dialog is shown
And the onboarding request status is "IN_REVIEW"''',
    "SIMPL-278_AC3": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Approve"
And the user confirms the dialog
Then the onboarding request "R" has the status "APPROVED"
And the page shows the request status "Approved"''',
    "SIMPL-278_AC4": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Reject"
Then a confirmation dialog is shown
And the onboarding request status is "IN_REVIEW"''',
    "SIMPL-31016_AC1": f'''{STD}
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "contact-{{RID}}@example.org"''',
})

# ---------------------------------------------------------------- delete (SIMPL-31018, 31019)
def _a_status(status, alias="R"):
    return f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" has an onboarding request "{alias}" in status "{status}"'''


S.update({
    "SIMPL-31018_AC1": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Delete" enabled''',
    "SIMPL-31018_AC2": _a_status("APPROVED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Delete" disabled''',
    "SIMPL-31018_AC3": _a_status("IN_REVIEW") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Delete"
Then the dialog shows "You are about to delete this onboarding request for the organisation {ORG:R}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"''',
    "SIMPL-31018_AC4": _a_status("IN_PROGRESS") + '''
And "applicant1" has an onboarding request "KEEP" in status "IN_PROGRESS"
And the onboarding request "R" is the current request
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Delete"
And the user confirms the dialog
Then the onboarding request no longer exists
And the page shows the list of onboarding requests with "KEEP"
And the table shows no row with "{ORG:R}"''',
    "SIMPL-31018_AC5": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And native confirmation dialogs are dismissed
And the user clicks "Delete"
And the user cancels the dialog
Then the onboarding request still exists
And the page shows the detail of the onboarding request "R"''',
    "SIMPL-31019_AC1": _a_status("APPROVED") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Delete" enabled''',
    "SIMPL-31019_AC2": _a_status("IN_REVIEW") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Delete" disabled''',
    "SIMPL-31019_AC3": _a_status("REJECTED") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Delete"
Then the dialog shows "You are about to delete a rejected onboarding request for the organisation {ORG:R}. Do you wish to proceed?"
When the user confirms the dialog
Then the onboarding request no longer exists
And the page does not show "{ORG:R}"''',
    "SIMPL-31019_AC4": _a_status("APPROVED") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Delete"
Then the dialog shows "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {ORG:R} will keep operating in the data space. Do you wish to proceed?"''',
    "SIMPL-31019_AC5": _a_status("APPROVED") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Delete"
And the user confirms the dialog
Then the onboarding request no longer exists
And the page shows the list of onboarding requests''',
    "SIMPL-31019_AC6": _a_status("REJECTED") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And native confirmation dialogs are dismissed
And the user clicks "Delete"
And the user cancels the dialog
Then the onboarding request still exists
And the page shows the detail of the onboarding request "R"''',
})

# ---------------------------------------------------------------- contact e-mail (SIMPL-31308, 31476)
S.update({
    "SIMPL-31308_AC1": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
Then the page shows the field "Organization contact email"
And the field "Organization contact email" is required
And the label "Organization contact email" has the tooltip "This email will be used to contact your organisation once onboarded, and can differ from your own account email."''',
    "SIMPL-31308_AC2": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
When the user fills "Organisation name" with "UI Org {{RID}}"
And the user selects "Consumer" in "Participant type"
Then the page shows the control "Submit" disabled
When the user fills "Organization contact email" with "ui-{{RID}}@example.org"
Then the page shows the control "Submit" enabled''',
    "SIMPL-31476_AC1": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Organisation contact email"
And the page shows "contact-{RID}@example.org"''',
})

# ---------------------------------------------------------------- applicant summary and status (SIMPL-261, 263, 264, 266, 4637, 4699, 5698, 6284)
SUBMIT_UI = '''And the user clicks "Submit"
And the user confirms the dialog'''
S.update({
    "SIMPL-261_AC1": f'''{STD}
And "newuser2" has no onboarding request
And "newuser2" is logged in to the onboarding UI
Then the page shows the fields "Organisation name, contact email, Participant type"
And the field "Organisation name" is required
And the field "Participant type" is required''',
    "SIMPL-261_AC2": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
{CREATE_FILL}
Then the page shows the detail of the newest onboarding request of "applicant1"
And the page shows the request status "In progress"
And the user cannot submit the onboarding request
When the user uploads the fixture "sample.pdf" to the document "Document A"
{SUBMIT_UI}
Then the onboarding request status becomes "IN_REVIEW"''',
    "SIMPL-261_AC3": _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
''' + SUBMIT_UI + '''
Then the page shows the detail of the onboarding request "R"
And the page shows the request status "In review"''',
    "SIMPL-261_AC4": _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
''' + SUBMIT_UI + '''
Then the page shows the detail of the onboarding request "R"
And the page shows "Consumer"
And the page shows "contact-{RID}@example.org"
And the page shows the request status "In review"''',
    "SIMPL-263_AC1": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-263_AC2": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the request status "In progress"''',
    "SIMPL-263_AC3": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows text matching "Request date.{0,5}\\d"''',
    "SIMPL-264_AC1": _a_status("APPROVED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-264_AC2": _a_status("APPROVED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the request status "Approved"''',
    "SIMPL-264_AC3": _a_status("APPROVED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows text matching "Last update date.{0,5}\\d"
And the page does not show "notary1"''',
    "SIMPL-266_AC1": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the detail of the onboarding request "R"''',
    "SIMPL-266_AC2": _a_status("IN_REVIEW") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the request status "In review"
Given the NOTARY has rejected the onboarding request with the cause "Rejected {RID}"
When the user reloads the page
Then the page shows the request status "Rejected"''',
    "SIMPL-266_AC3": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Rejected {RID}"
And the page shows text matching "Last update date.{0,5}\\d"''',
    "SIMPL-4637_AC1": _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Consumer"
And the page shows the request status "In progress"
And the page shows text matching "Last update date.{0,5}\\d"
And the page shows "Document A"
And the page shows "sample.pdf"
And the page does not show text matching "\\bCSR\\b"''',
    "SIMPL-4637_AC3": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Rejected {RID}"''',
    "SIMPL-4637_AC4": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the field "comment"
And the field "comment" is editable''',
    "SIMPL-4637_AC5": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user writes the comment "Applicant note {RID}"
And the user sends the comment
Then the comment "Applicant note {RID}" is shown with a timestamp''',
    "SIMPL-4699_AC1": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the request status "Rejected"''',
    "SIMPL-4699_AC2": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Rejected {RID}"''',
    "SIMPL-4699_AC3": _a_status("REJECTED") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows "Rejected {RID}"
And the page shows text matching "Last update date.{0,5}\\d"''',
    "SIMPL-5698_AC1": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
{CREATE_FILL}
Then the page shows the detail of the newest onboarding request of "applicant1"
And the page shows "Document A"
And the page shows "Description of Document A"''',
    "SIMPL-5698_AC2": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
{CREATE_FILL}
Then the page shows the detail of the newest onboarding request of "applicant1"
And the page shows the request status "In progress"
When the user uploads the fixture "sample.pdf" to the document "Document A"
{SUBMIT_UI}
Then the onboarding request status becomes "IN_REVIEW"''',
    "SIMPL-5698_AC3": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the user cannot submit the onboarding request''',
    "SIMPL-5698_AC4": _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
''' + SUBMIT_UI + '''
Then the page shows text matching "submitted|success"''',
    "SIMPL-6284_AC1": _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Submit"''',
    "SIMPL-6284_AC2": _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Submit"
Then a confirmation dialog is shown
And the onboarding request status is "IN_PROGRESS"''',
})

# ---------------------------------------------------------------- applicant: requested documents (SIMPL-4650)
REQ_DOC = _a_status("IN_REVIEW") + '''
And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
And the NOTARY has requested a revision
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
S.update({
    "SIMPL-4650_AC1": REQ_DOC + '''
Then the page shows "Extra {RID}"
And the document "Extra {RID}" has an enabled file input''',
    "SIMPL-4650_AC2": REQ_DOC + '''
Then the document "Extra {RID}" shows "application/pdf"''',
    "SIMPL-4650_AC3": REQ_DOC + '''
Then the document "Extra {RID}" accepts only "application/pdf" files''',
    "SIMPL-4650_AC4": REQ_DOC + '''
And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
Then the document "Extra {RID}" shows "sample.pdf"
And the document "Extra {RID}" shows text matching "\\d{1,4}[/.-]\\d{1,2}[/.-]\\d{1,4}"''',
    "SIMPL-4650_AC5": REQ_DOC + '''
And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
Then the document "Extra {RID}" shows "sample.pdf"
When the user clicks "Submit"
And the user confirms the dialog
Then the onboarding request status becomes "IN_REVIEW"''',
    "SIMPL-4650_AC6": REQ_DOC + '''
And the API call "PATCH /v1/onboardingRequests/*/documents" fails with status 500
And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
Then the page shows "Error uploading file, try again"''',
})

# ---------------------------------------------------------------- documents and downloads (SIMPL-4652, 4653)
NOTARY_DOCS = _a_status("IN_REVIEW") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"'''
APPL_DOCS = _a_status("IN_PROGRESS") + '''
And "applicant1" has uploaded all mandatory documents
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
S.update({
    "SIMPL-4652_AC1": NOTARY_DOCS + '''
Then the page shows "Document A"
And the page shows "sample.pdf"''',
    "SIMPL-4652_AC2": NOTARY_DOCS + '''
Then the download of the document "Document A" gives the content of the fixture "sample.pdf"''',
    "SIMPL-4652_AC3": NOTARY_DOCS + '''
Then the download of the document "Document A" gives the content of the fixture "sample.pdf"
And the downloaded file is named "sample.pdf"''',
    "SIMPL-4652_AC4": NOTARY_DOCS + '''
Then the page shows the control "Approve" enabled
And the page shows the control "Reject" enabled
And the page shows the control "Request Revision" enabled
And the page shows a control matching "additional document"
And the page shows the field "comment"''',
    "SIMPL-4653_AC1": APPL_DOCS + '''
Then the page shows "Document A"
And the page shows "sample.pdf"''',
    "SIMPL-4653_AC2": APPL_DOCS + '''
Then the download of the document "Document A" gives the content of the fixture "sample.pdf"''',
    "SIMPL-4653_AC3": APPL_DOCS + '''
Then the download of the document "Document A" gives the content of the fixture "sample.pdf"
And the downloaded file is named "sample.pdf"''',
})

# ---------------------------------------------------------------- comments (SIMPL-4655 NOTARY, 4690 APPLICANT)
N_COMMENT = _a_status("IN_REVIEW") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
A_COMMENT = _a_status("IN_PROGRESS") + '''
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
S.update({
    "SIMPL-4655_AC1": N_COMMENT + '''
Then the page shows the field "comment"
And the field "comment" is editable''',
    "SIMPL-4655_AC2": N_COMMENT + '''
And the user writes the comment "Notary note {RID}"
Then the field "comment" holds "Notary note {RID}"''',
    "SIMPL-4655_AC3": N_COMMENT + '''
And the user writes the comment "Notary note {RID}"
And the user sends the comment
Then the page shows "Notary note {RID}"''',
    "SIMPL-4655_AC4": N_COMMENT + '''
And the user writes the comment "Notary note {RID}"
And the user sends the comment
Then the comment "Notary note {RID}" is shown with a timestamp and the username "notary1"''',
    "SIMPL-4655_AC5": f'''{STD}
And "applicant1" has created an onboarding request "R" for "CONSUMER"
And "applicant1" has added the comment "Applicant earlier {{RID}}"
And "applicant1" has uploaded all mandatory documents
And "applicant1" has submitted the onboarding request
And the onboarding request status becomes "IN_REVIEW"
And "notary1" has added the comment "Notary earlier {{RID}}"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user writes the comment "Notary now {{RID}}"
And the user sends the comment
Then the page shows "Applicant earlier {{RID}}"
And the page shows "Notary earlier {{RID}}"
And the page shows "Notary now {{RID}}"''',
    "SIMPL-4690_AC1": A_COMMENT + '''
Then the page shows the field "comment"
And the field "comment" is editable''',
    "SIMPL-4690_AC2": A_COMMENT + '''
And the user writes the comment "Applicant note {RID}"
Then the field "comment" holds "Applicant note {RID}"''',
    "SIMPL-4690_AC3": A_COMMENT + '''
And the user writes the comment "Applicant note {RID}"
And the user sends the comment
Then the page shows "Applicant note {RID}"''',
    "SIMPL-4690_AC4": A_COMMENT + '''
And the user writes the comment "Applicant <b>note</b> {RID}"
And the user sends the comment
Then the comment "Applicant <b>note</b> {RID}" is shown with a timestamp and the username "applicant1"''',
    "SIMPL-4690_AC5": f'''{STD}
And "applicant1" has created an onboarding request "R" for "CONSUMER"
And "applicant1" has added the comment "Applicant earlier {{RID}}"
And "applicant1" has uploaded all mandatory documents
And "applicant1" has submitted the onboarding request
And the onboarding request status becomes "IN_REVIEW"
And "notary1" has added the comment "Notary earlier {{RID}}"
And the NOTARY has requested a revision
And "applicant1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user writes the comment "Applicant now {{RID}}"
And the user sends the comment
Then the page shows "Applicant earlier {{RID}}"
And the page shows "Notary earlier {{RID}}"
And the page shows "Applicant now {{RID}}"''',
})

# ---------------------------------------------------------------- rejection (SIMPL-4697)
N_REVIEW = _a_status("IN_REVIEW") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
S.update({
    "SIMPL-4697_AC1": N_REVIEW + '''
Then the page shows the control "Reject" enabled''',
    "SIMPL-4697_AC2": N_REVIEW + '''
And the user clicks "Reject"
Then the dialog shows a text field''',
    "SIMPL-4697_AC3": N_REVIEW + '''
And the user clicks "Reject"
And the user fills the text field of the dialog with "Cause {RID}"
Then the dialog shows a text field''',
    "SIMPL-4697_AC4": N_REVIEW + '''
And the user clicks "Reject"
And the user fills the text field of the dialog with "Cause {RID}"
And the user confirms the dialog
Then the onboarding request "R" has the status "REJECTED"
And the page shows the request status "Rejected"''',
    "SIMPL-4697_AC5": N_REVIEW + '''
And the user clicks "Reject"
And the user fills the text field of the dialog with "Cause {RID}"
And the user confirms the dialog
Then the page shows "Cause {RID}"
And the page shows text matching "Last update date.{0,5}\\d"''',
})

# ---------------------------------------------------------------- procedures summary and creation (SIMPL-4746, 4747, 9746, 8887)
S.update({
    "SIMPL-4746_AC1": f'''{LOGIN_T}
Then the page shows the control "Consumer"
And the page shows the control "Data Provider"
And the page shows the control "Infrastructure Provider"
And the page shows the control "Application Provider"''',
    "SIMPL-4746_AC2": f'''{STD}
And {LOGIN_T[6:]}
When the user opens the onboarding procedure of "Consumer"
Then the page shows "Document A"
And the page shows "Description of Document A"''',
    "SIMPL-4746_AC3": f'''{STD}
And {LOGIN_T[6:]}
When the user opens the onboarding procedure of "Consumer"
Then the page shows the control "Edit" enabled''',
    "SIMPL-4746_AC4": f'''{NO_LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
Then the page shows the control "Define Onboarding Procedure" enabled''',
    "SIMPL-4746_AC5": f'''{STD}
And {LOGIN_T[6:]}
When the user opens the onboarding procedure of "Consumer"
Then the page shows "Consumer"
And the page shows "Document A"
And the page shows "Description of Document A"''',
})
NEW_PROC = f'''{NO_LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Define Onboarding Procedure"'''
NEW_DOC = '''And the user fills "Expiration timeframe" with "10"
And the user selects "Day" in "unit"
And the user clicks "Add Documents"
And the user clicks "User Upload"
And the user fills the last "Document Name" field with "Licence {RID}"
And the user fills the last "Document Description" field with "Business licence {RID}"
And the user selects "application/pdf" in the last "MIME type" field'''
S.update({
    "SIMPL-4747_AC1": f'''{NO_LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
Then the page shows the control "Define Onboarding Procedure"''',
    "SIMPL-4747_AC2": f'''{NEW_PROC}
And the user clicks "Add Documents"
And the user clicks "User Upload"
Then the page shows the field "Document Name"
When the user clicks "Add Documents"
And the user clicks "User Upload"
Then the page shows the field "Document Description"''',
    "SIMPL-4747_AC3": f'''{NEW_PROC}
And the user clicks "Add Documents"
And the user clicks "User Upload"
Then the page shows the field "Document Description"
And the field "Document Description" is editable''',
    "SIMPL-4747_AC4": f'''{NEW_PROC}
And the user clicks "Add Documents"
And the user clicks "User Upload"
Then the select "MIME type" offers "application/pdf"''',
    "SIMPL-4747_AC5": f'''{NEW_PROC}
{NEW_DOC}
And the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" exists with the document template "Licence {{RID}}"''',
    "SIMPL-4747_AC6": f'''{NEW_PROC}
{NEW_DOC}
And the user clicks "Save"
And the user reloads the page
And the user opens the onboarding procedure of "Application Provider"
Then the page shows "Licence {{RID}}"''',
    "SIMPL-4747_AC7": f'''{NEW_PROC}
{NEW_DOC}
And the user clicks "Save"
And the user reloads the page
And the user opens the onboarding procedure of "Application Provider"
Then the page shows "Business licence {{RID}}"
And the page shows "application/pdf"''',
    "SIMPL-9746_AC1": f'''{NEW_PROC}
Then the page shows the field "unit"
And the field "unit" is required
And the select "unit" offers options matching "hour, day, year"''',
    "SIMPL-9746_AC2": f'''{NEW_PROC}
And the user fills "Expiration timeframe" with "5"
And the user selects "Hour" in "unit"
And the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" has the expiration timeframe 5 "HOUR"''',
    "SIMPL-9746_AC3": f'''{STD}
And {LOGIN_T[6:]}
When the user opens the onboarding procedure of "Consumer"
Then the page shows text matching "1000\\s*Days?"''',
    "SIMPL-8887_AC1": f'''{LIFE}
And {LOGIN_T[6:]}
{DOCS_EDIT_ADD}
And the user clicks "User Upload"
Then the last "Document Name" field is required''',
    "SIMPL-8887_AC2": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Documents"
And the user clicks "Edit Documents"
And the user fills the first "Document Name" field with "Renamed {{RID}}"
And the user clicks "Save Changes"
Then the template for "APPLICATION_PROVIDER" exists with the document template "Renamed {{RID}}"''',
    "SIMPL-8887_AC3": f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Documents"
Then the page shows "Document A"''',
})

# ---------------------------------------------------------------- notary actions (SIMPL-6283, 8226)
S.update({
    "SIMPL-6283_AC1": N_REVIEW + '''
Then the page shows the control "Request Revision" enabled''',
    "SIMPL-6283_AC2": N_REVIEW + '''
And the user clicks "Request Revision"
Then a confirmation dialog is shown
And the onboarding request status is "IN_REVIEW"''',
    "SIMPL-6283_AC3": N_REVIEW + '''
And the user clicks "Request Revision"
And the user confirms the dialog
Then the onboarding request "R" has the status "IN_PROGRESS"''',
    "SIMPL-6283_AC4": N_REVIEW + '''
And the user clicks "Request Revision"
And the user confirms the dialog
Then the page shows the request status "In progress"''',
    "SIMPL-6283_AC5": _a_status("IN_PROGRESS") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the page shows the control "Request Revision" disabled''',
    "SIMPL-6283_AC6": _a_status("IN_PROGRESS") + '''
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
Then the comment box cannot be used
When the user clicks "Documents"
Then the control "additional document" is missing or disabled''',
    "SIMPL-8226_AC1": '''Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
And the template for "DATA_PROVIDER" has an active content check rule "broken" on "Document A" with required true and auto approval false, and the validation service answers "an error"
And "applicant1" has created an onboarding request "R" for "DATA_PROVIDER"
And "applicant1" has uploaded all mandatory documents
And "applicant1" has submitted the onboarding request
And the onboarding request status becomes "IN_REVIEW"
And the validation service now answers "slowly" for the rule "broken"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
And the user clicks "Retry Failed Rules"
And the user confirms the dialog when one is shown
Then the onboarding request status becomes "EVALUATING" within 5 seconds
And the rule execution of "broken" on the document "Document A" is "IN_PROGRESS"''',
    "SIMPL-8226_AC2": '''Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
And the template for "DATA_PROVIDER" has an active content check rule "fine" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
And "applicant1" has created an onboarding request "R" for "DATA_PROVIDER"
And "applicant1" has uploaded all mandatory documents
And "applicant1" has submitted the onboarding request
And the onboarding request status becomes "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Documents"
Then the page shows "Document A"
And the page does not show the control "Retry Failed Rules"''',
    "SIMPL-8226_AC3": N_REVIEW + '''
And the user clicks "Documents"
Then the page shows "Document A"
And the page does not show the control "Retry Failed Rules"''',
})

# ---------------------------------------------------------------- identity attributes (SIMPL-8227 template, 8228 request)
TPL_ATTR = f'''{LIFE}
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Identity Attributes"'''
S.update({
    "SIMPL-8227_AC1": TPL_ATTR + '''
Then the page shows the control "Edit Attributes"
And the page does not show "{CODE:6}"''',
    "SIMPL-8227_AC2": TPL_ATTR + '''
And the user clicks "Edit Attributes"
Then the page shows the control "Add Attribute"
And the page does not show "{CODE:6}"''',
    "SIMPL-8227_AC3": TPL_ATTR + '''
And the user clicks "Edit Attributes"
And the user clicks "Add Attribute"
Then the dialog shows "{CODE:6}"
And the dialog shows "{CODE:7}"''',
    "SIMPL-8227_AC4": TPL_ATTR + '''
And the user clicks "Edit Attributes"
And the user clicks "Add Attribute"
And the user picks "{CODE:6}" in the dialog
And the user clicks "Add" in the dialog
Then no dialog is shown
And the page shows "{CODE:6}"
When the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" has the identity attribute "{CODE:6}"''',
    "SIMPL-8227_AC5": f'''{LIFE}
And the onboarding procedure template for "APPLICATION_PROVIDER" has the identity attributes "{{CODE:6}}"
And {LOGIN_T[6:]}
{OPEN_LIFE}
And the user clicks "Identity Attributes"
And the user clicks "Edit Attributes"
And the user clicks the trash icon of "{{CODE:6}}"
And the user clicks "Save"
Then the template for "APPLICATION_PROVIDER" has no identity attribute
And the page shows the control "Edit Attributes"''',
})
REQ_ATTR = '''Given the onboarding procedure template for "CONSUMER" has the standard configuration
And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
And "applicant1" has an onboarding request "R" in status "%s"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"'''
S.update({
    "SIMPL-8228_AC1": (REQ_ATTR % "IN_PROGRESS") + '''
And the user clicks "Recap"
Then the page shows "{CODE:6}"''',
    "SIMPL-8228_AC2": (REQ_ATTR % "IN_REVIEW") + '''
And the user clicks "Identity Attributes"
And the user clicks "Add Attribute"
Then the dialog shows "{CODE:7}"
And the dialog does not show "{CODE:6}"''',
    "SIMPL-8228_AC3": (REQ_ATTR % "IN_REVIEW") + '''
And the user clicks "Identity Attributes"
And the user clicks "Add Attribute"
And the user picks "{CODE:7}" in the dialog
And the user clicks "Add" in the dialog
Then the page shows "{CODE:7}"''',
    "SIMPL-8228_AC4": (REQ_ATTR % "IN_REVIEW") + '''
And the user clicks "Identity Attributes"
And the user clicks "Add Attribute"
And the user picks "{CODE:7}" in the dialog
And the user clicks "Add" in the dialog
And the user clicks "Save"
Then the onboarding request "R" has the identity attribute "{CODE:7}"
And the onboarding request "R" has the identity attribute "{CODE:6}"''',
    "SIMPL-8228_AC5": (REQ_ATTR % "IN_REVIEW") + '''
And the user clicks "Identity Attributes"
And the user clicks the trash icon of "{CODE:6}"
And the user clicks "Save"
Then the onboarding request "R" does not have the identity attribute "{CODE:6}"''',
    "SIMPL-8228_AC6": '''Given the onboarding procedure template for "CONSUMER" has the standard configuration
And the onboarding procedure template for "CONSUMER" has no identity attribute
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Approve"
And the user tries to confirm the dialog
Then the onboarding request status stays "IN_REVIEW" for 3 seconds
And the page shows the request status "In review"''',
    "SIMPL-8228_AC7": '''Given the onboarding procedure template for "CONSUMER" has the standard configuration
And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6},{CODE:7}"
And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
And the Security Attributes Provider no longer lists the identity attribute "{CODE:7}"
And "notary1" is logged in to the onboarding UI
When the user opens the onboarding request "R"
And the user clicks "Approve"
Then the dialog shows text matching "{CODE:7}.{0,40}no longer valid for this data space"''',
})

# ---------------------------------------------------------------- access (SIMPL-246, 255, 256, 259, 260, 271, 272)
TO_KC = '''Given a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"'''
S.update({
    "SIMPL-246_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-246_AC2": TO_KC + '''
Then the Keycloak login page is shown
And the page shows the fields "Username or email, Password"''',
    "SIMPL-246_AC3": TO_KC + '''
And the user logs in on the Keycloak page as "manager1"
Then the user is back in the onboarding UI
And the page shows text matching "onboarding procedures?"
And the page shows the control "Consumer"
And the page does not show "Access denied"''',
    "SIMPL-255_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-255_AC2": TO_KC + '''
Then the Keycloak login page is shown
And the page shows the fields "Username or email, Password"''',
    "SIMPL-255_AC3": TO_KC + '''
And the user logs in on the Keycloak page as "other1"
Then the user is back in the onboarding UI
And the page shows "Access denied"''',
    "SIMPL-256_AC1": '''Given a visitor without a session opens the start page
Then the page shows text matching "onboarding"
And the page shows the control "Access the onboarding portal"''',
    "SIMPL-259_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-259_AC2": TO_KC + '''
And the user logs in on the Keycloak page as "nobody{RID}" with a wrong password
Then the Keycloak login page is still shown with an error''',
    "SIMPL-260_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-260_AC2": f'''{STD}
And "applicant1" has no onboarding request
And a visitor without a session opens the start page
When the user clicks "Access the onboarding portal"
And the user logs in on the Keycloak page as "applicant1"
Then the user is back in the onboarding UI
And the page shows the request creation form''',
    "SIMPL-260_AC3": f'''{STD}
And "applicant1" has no onboarding request
And "applicant1" is logged in to the onboarding UI
When the user opens the path "/"
And the user clicks "Access the onboarding portal"
Then the user is back in the onboarding UI
And the page shows the request creation form''',
    "SIMPL-271_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-271_AC2": TO_KC + '''
And the user logs in on the Keycloak page as "other1"
Then the user is back in the onboarding UI''',
    "SIMPL-271_AC3": TO_KC + '''
And the user logs in on the Keycloak page as "other1"
Then the user is back in the onboarding UI
And the page shows "Access denied"
And the page does not show the field "Applicant email"''',
    "SIMPL-272_AC1": TO_KC + '''
Then the Keycloak login page is shown''',
    "SIMPL-272_AC2": TO_KC + '''
And the user logs in on the Keycloak page as "notary1"
Then the user is back in the onboarding UI''',
    "SIMPL-272_AC3": TO_KC + '''
And the user logs in on the Keycloak page as "notary1"
Then the user is back in the onboarding UI
And the table shows the columns "Status, Applicant email"
And the page does not show "Access denied"''',
})

# ---------------------------------------------------------------- scenarios that stay manual (reason, open question)
MANUAL = {
    "SIMPL-20250_AC9": "reads the deployment documentation of the UI component; not a browser behaviour. "
                       "Question: where is the deployment documentation published for the tests to read?",
    "SIMPL-20516_AC5": "reads the deployment documentation of the UI component; not a browser behaviour. "
                       "Question: where is the deployment documentation published for the tests to read?",
    "SIMPL-22684_AC4": "needs Keycloak terms and conditions enabled with customised labels; the test realm of E1 "
                       "does not enable them. Question: should the test realm enable terms and conditions, and "
                       "with which termsText?",
    "SIMPL-24286_AC1": "needs a store where no participant type has a template; templates of the other types are "
                       "shared and may be in use (D21), and tests may not reset the store. The D21 data override "
                       "removes only APPLICATION_PROVIDER. Question: may the suite stub the template list in the "
                       "browser, and which call does the UI use for it?",
    "SIMPL-5698_AC5": "conflicts with SIMPL-24286/AC2 and D14: a participant type without a template is not offered "
                      "on the creation form, so it cannot be selected and the message can never appear. Question: "
                      "which criterion wins, and is SIMPL-5698/AC5 retired?",
    "SIMPL-8500_AC4": "checks that the side rule menu 'highlights' the selected child rule; no decision says how "
                      "the selection is shown (text, state or ARIA attribute). Question: which accessible state marks "
                      "the selected rule (for example aria-current)?",
    "SIMPL-8500_AC10": "'configured maximum' nesting is depth 3 (D8), but no decision says which levels count "
                       "toward the depth in the editor or how the UI shows that no child can be added. Question: "
                       "is the top composite level 1, and is the add-child control hidden or disabled at the limit?",
}
