<!--
key: SIMPL-8957
type: Story
summary: Export Kibana reports into PDF files
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Observability]
affected_release: [Major Release Q4-2025]
parents: [SIMPL-19822]
created: 2024-12-30
updated: 2026-12-03
-->

# SIMPL-8957 - Export Kibana reports into PDF files

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2932](../../../README.md) (L1) › [SIMPL-18778](../../README.md) (L2) › [SIMPL-19822](../README.md) (Epic) › SIMPL-8957 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** an IT Admin,

**I want** to export Kibana report into PDF files,

**so** that I can easily share, archive, and print these reports for offline access, presentations, and record-keeping.

**Acceptance Criteria:**

- **Export Functionality:** All reports available in Kibana monitoring tool, including summary reports, trend analysis reports, data transfer reports, audit reports, performance reports, must have the option to be exported as PDF file.
- **User interface**: The export feature must be available via a user interface. This user interface must meet the following requirements:
  - Keycloak authentication (users not entitled for Kibana access should not be able to access this PDF generation tool)
  - web-based and graphical
  - gather the list of Kibana dashboards eligible for export
  - generate a PDF report based on a dashboard name and specific time range
  - generate an aggregated PDF report when selecting multiple dashboards simultaneously
  - propose to download and archive the generated PDF reports in a S3 Bucket
- **PDF Integrity:** The exported PDF documents must accurately represent the content and layout of the reports as displayed in the Kibana monitoring interface, including:
  - All data, tables, charts, and visualizations.
  - Proper formatting (fonts, colors, spacing).
  - Report headers and footers (with relevant metadata like generation date/time).
- **File Naming:** Exported PDF files should have clear and consistent file names that include the report name and date/time of generation (e.g., "Data_Transfer \_Report_20241230.pdf").
- **Accessibility:** The exported PDF documents should be accessible to users with disabilities, adhering to accessibility standards (e.g., WCAG).
- **Performance:** The export process should be efficient and performant, even for large and complex reports. All reports should complete generation with P95 less than 10s.

**Documentation:**

\[REDACTED\]

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19822 - A Participant exports a report created for their logs, metrics and stored alerts](../README.md) (Epic)

