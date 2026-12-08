<!--
key: SIMPL-13605
type: Story
summary: "[UI] Upload Deployment Script in Popup Window"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-21309]
created: 2025-05-26
updated: 2026-12-01
-->

# SIMPL-13605 - [UI] Upload Deployment Script in Popup Window

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14732](../../README.md) (L2) › [SIMPL-21309](../README.md) (Epic) › SIMPL-13605 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider creating a resource description for an infrastructure resource,

**I want** to fill out the deployment script popup with Title, Description, Cloud -Provider- Environment, and upload a deployment script,

**So that** I can associate a valid deployment script with my infrastructure resource description.

---

##### Steps

1. **Provider opens the infrastructure resource description form** and clicks **"Add deployment script +"**.
2. A **popup window** opens displaying a form with the following **mandatory fields**: **Title** (text), **Description** (text), **Cloud Environment** (dropdown), and **Add script file** (file upload widget, only one file allowed).
3. The **file upload widget** supports drag-and-drop and upload from device. Once the file is uploaded the URL link to the script file is displayed.
4. After successful upload, the **uploaded file name is displayed** and a **bin (remove) button** appears.
5. **All fields must be filled**. When the provider clicks **Submit**, the **UI validates** the presence of all required fields and **shows inline errors** if any are **missing or invalid**.
6. The **Deployment Script Management Component**, **owned by the Infrastructure Team**, performs backend validation of the deployment script and returns either a **deployment script ID** (on success) or **validation errors** (on failure).
7. If validation is successful, the **popup closes**, the **deployment script ID is auto-filled** in the **main infrastructure resource form**, and a **visual indicator** (e.g., filename badge) confirms the upload.
8. If the script is invalid, the **popup remains open** and displays **specific error messages from the backend** for correction.
9. Clicking **Cancel** closes the popup **without saving or submitting** the deployment script.
10. While the popup is open, the **main resource description form is non-interactive** (**modal behavior**).

---

##### Acceptance Criteria

**Scenario 1: Display Upload Form in Popup**

Given the provider clicks "Add deployment script +"

When the upload popup opens

Then the form fields Title, Description, Cloud Environment, and File Upload are shown and mandatory

**Scenario 2: File Upload Widget UI**

Given the form to upload a deployment script for a resource description is visible

When the provider drags/drops or uploads a file from its device

Then the file name is displayed

And a remove (bin) button appears next to it

**Scenario 3: Validate Form Before Submit**

Given the provider fills out the form and does not fill all fields or provides incorrect values

When the provider clicks Submit

Then inline errors are shown for missing or invalid fields

And the popup remains open for correction

**Scenario 4: Submit Deployment Script Successfully**

Given the provider has provided correct values for all fields and uploaded a valid deployment script

When the provider submits

Then the popup closes

And the main form shows a visual indicator with the uploaded script info and deployment script id

**Scenario 5: Handle Submission Errors**

Given the provider has provided correct values for all fields but uploaded an invalid deployment script

When the provider submits

Then error messages related to deployment script validation are shown in the popup

And the popup remains open for correction

**Scenario 6: Cancel Upload**

Given the popup is open

When the provider clicks Cancel

Then the popup closes without saving or submitting

---

**Technical description**:

The Deployment Script Mgmt. Component also has an API to upload the Deployment Script, so the idea is to Use the UI of the SD Tooling and upload the Deployment Script via the API of the Deployment Script Mgmt. Component and then retrieve the ID automatically and put it into the Resource Description for seamless user experience.

API: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/script-management-api.yaml\]

About the Hardcoded Provider List - we don't know which provider's will be supported, so would initially hardcode a list of default values, that later on can be replaced by an API where we can retrieve all supported providers from.

**Retrieval of the Deployment Script ID:**

*\[image: image-2025-05-16-12-37-09-661.png\]*

---

**Link to Figma mockup:**

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2408-29308&t=wKHDnMbpPZCRNLNc-0\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21309 - A Provider uploads a deployment script to a new infrastructure Resource description via UI](../README.md) (Epic)

