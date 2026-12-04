# SIMPL-2815: [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-07-12, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-2815 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user of an applicant dataspace participant, responsible for onboarding the applicant dataspace participant

**I want** to

to fill a registration form, requesting the following fields:\
* Email;\
* Organization name;\
* Participant type (one between Consumer, Application Provider, Data Provider, Infrastructure Provider);\
* Surname;\
* Name;\
* Username;\
* Password (with password confirmation);

**So that**

I get:\
- a greetings page showing my login credentials;\
- a link to navigate to the application submission form.

Acceptance Criteria:\
# An applicant dataspace participant user accessing the registration form, should see input fields for:\
##     Email;\
##     Organization name;\
##     Participant type;\
##     Surname;\
##     Name;\
##     Username;\
##     Password;\
##     Password confirmation.\
# An applicant dataspace participant user provides the input for all required fields:\
##     Email - must be a valid email format;\
##     Organization name - an arbitrary string of length greater than 0;\
##     Participant type - a selected element from a combo box composed by Consumer, Application Provider, Data Provider, Infrastructure Provider;\
##     Surname - an arbitrary string of length greater than 0;\
##     Name - an arbitrary string of length greater than 0;\
##     Username - an arbitrary string of length greater than 0;\
##     Password - must match the password confirmation\
##     Password rules: must be at least 8 characters; must contain at least a capital letter and at least a lowercase letter; must contain at least one number; must contain at least one special character/symbol\
##     Password confirmation - must match the password.\
# When an applicant dataspace participant user submits the registration form, should receive a greetings page displaying the login credentials.\
# When an applicant dataspace participant user submits a form with any value that is not following the format description, the submission will be halted and an error message will be displayed.\
# An applicant dataspace participant user receives the login credentials on the greetings page and by clicking on the provided link, he/she should be navigated to the application submission form.
