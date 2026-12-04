# SIMPL-3910: [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-08-26, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-3910 (collected 2026-12-02)

## Description and acceptance criteria

This story improves the password rules for the form submission of the temporary users credentials. Related to [SIMPL-2815](https://jira.simplprogramme.eu/browse/SIMPL-2815)

**As A**

user responsible for onboarding an applicant dataspace participant

**I want** to**

fill a registration form, requesting the following fields:\
* Email;\
* Organization name;\
* Participant type (one between Consumer, Application Provider, Data Provider, Infrastructure Provider);\
* Surname;\
* Name;\
* Username;\
* Password (with password confirmation);

and then get:\
- a greetings page showing my login credentials;\
- a link to navigate to the onboarding request submission form.

**So that**

I can start the process of being onboarded

Acceptance Criteria:\
# **An applicant dataspace participant user accessing the registration form, should see input fields for:**\
##     **Email;**\
##     **Organization name;**\
##     **Participant type;**\
##     **Surname;**\
##     **Name;**\
##     **Username;**\
##     **Password;**\
##     **Password confirmation.**\
# **An applicant dataspace participant user provides the input for all required fields:**\
##     **Email - must be a valid email format;**\
##     **Organization name - an arbitrary string of length greater than 0;**\
##     **Participant type - a selected element from a combo box composed by Consumer, Application Provider, Data Provider, Infrastructure Provider;**\
##     **Surname - an arbitrary string of length greater than 0;**\
##     **Name - an arbitrary string of length greater than 0;**\
##     **Username - an arbitrary string of length greater than 0;**\
##     **Password - must match the password confirmation**\
##     **Password rules:**\
### **must be at least 10 characters;**\
### **must be at most 64 characters;**\
### **must not contain Email, Organization name, Surname, Name, Username portions greater than 4 characters;**\
### **must have at least 1 uppercase character (A-Z);**\
### **must have at least 1 lowercase character (a-z);**\
### **must have at least 1 numeric character (0-9);**\
### **must have at least 1 special character (!"#$%&'(){*}+,-./:;<=>?@[]^_`\{|}~);**\
##     **Password confirmation - must match the password.**\
# **When an applicant dataspace participant user submits the registration form, should receive a greetings page displaying the login credentials.**\
# **When an applicant dataspace participant user submits a form with any value that is not following the format description, the submission will be halted and an error message will be displayed.**\
# **An applicant dataspace participant user receives the login credentials on the greetings page and by clicking on the provided link, he/she should be navigated to the application submission form.**\
# **Until every fields aren't fulfilled with valid data the "Create Credentials" submit button is disabled, inhibiting the credential creation to be finalized.**
