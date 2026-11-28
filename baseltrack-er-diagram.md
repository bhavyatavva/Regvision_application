# BaselTrack — Enterprise Crow's Foot ER Diagram

This Entity-Relationship (ER) diagram captures all **8 BaselTrack Modules**, **27 Entities**, primary keys (`PK`), foreign keys (`FK`), unique keys (`UK`), attributes, and **31 Crow's Foot relationships** derived directly from the BaselTrack UI modules.

> **Interactive Viewer & PNG/SVG Export:** Open `baseltrack-er-diagram.html` directly in Chrome (via File Explorer or `/baseltrack-er-diagram.html`) to browse all 8 named modules, inspect columns, and download high-resolution **PNG**, **SVG**, **.mmd**, or **.md** files.

## Module Inventory

| Module | Module Name | Entities |
| :--- | :--- | :--- |
| **Module 01** | User & Access Management | `ROLE`, `USER` |
| **Module 02** | Configuration Management | `APP_MODULE`, `SYSTEM_CONFIG`, `REPORT_TEMPLATE`, `REPORTING_CALENDAR`, `AUDIT_TRAIL` |
| **Module 03** | Data Ingestion | `SOURCE_SYSTEM`, `DATA_FEED`, `INGESTION_ACTIVITY` |
| **Module 04** | Data Quality & Validation | `INTAKE_FILE`, `VALIDATION_RUN`, `DQ_ISSUE`, `REVALIDATION_REQUEST` |
| **Module 05** | Basel IV Calculations | `CALCULATION_RESULT`, `CALCULATION_LINE_ITEM` |
| **Module 06** | Reconciliation | `RECONCILIATION_RESULT`, `VARIANCE_RESULT`, `EXCEPTION_ITEM`, `INVESTIGATION_CASE`, `EVIDENCE_DOCUMENT`, `APPROVAL_CASE`, `RECONCILIATION_AUDIT_LOG` |
| **Module 07** | Report Management | `GENERATED_REPORT`, `WORKFLOW_REPORT`, `WORKFLOW_STAGE_HISTORY` |
| **Module 08** | Query Management | `REPORT_QUERY` |

## Crow's Foot Legend

| Symbol | Meaning |
| :--- | :--- |
| `\|\|` | Exactly one (mandatory) |
| `o\|` | Zero or one (optional) |
| `\|{` | One or more (mandatory many) |
| `o{` | Zero or more (optional many) |

## Complete Entity-Relationship Diagram

```mermaid
erDiagram
    %% MODULE 01: USER & ACCESS MANAGEMENT
    ROLE {
        string role_id PK "e.g. ROL001"
        string role_key UK "superadmin, doa, dqa, rra"
        string role_name
        string description
        string status "Active | Inactive"
    }

    USER {
        string user_id PK "e.g. USR001"
        string username UK "Employee ID (EMP1001)"
        string full_name
        string department
        string email
        string phone
        string role_id FK
        string status "Active | Inactive"
    }

    %% MODULE 02: CONFIGURATION MANAGEMENT
    APP_MODULE {
        int id PK
        string module_code UK "MOD-001"
        string name
        string status "Active | Inactive"
    }

    SYSTEM_CONFIG {
        string config_code PK "CFG001"
        string module_code FK
        string config_name
        string config_value
        string status "Active | Inactive"
        string description
    }

    REPORT_TEMPLATE {
        int id PK
        string template_code UK "B4C_001"
        string name
        string description
        string version "v1.4"
        text template_body
        string status "Active | Inactive"
    }

    REPORTING_CALENDAR {
        string report_id PK "REP-001"
        string template_code FK
        string report_name
        string regulator "RBI, EBA, PRA, ECB"
        string reporting_period "Oct-2026 | Q3-2026"
        string frequency "Monthly | Quarterly"
        string owner_team "Finance | Treasury | Risk"
        string reviewer_team
        date due_date
        string status "Draft | In Review | Approved | Submitted"
    }

    AUDIT_TRAIL {
        string log_id PK "LOG-001"
        string module_name
        string processed_by_user_id FK
        string action "Create | Update | Close | Upload"
        string description
        string previous_value
        string new_value
        datetime updated_time
    }

    %% MODULE 03: DATA INGESTION
    SOURCE_SYSTEM {
        string source_id PK "SRC001"
        string name "Core Banking System"
        string category "Core Banking | Loans | Treasury | Finance"
        string connection_type "Database | API | SFTP | File Upload"
        string status "Connected | Disconnected"
    }

    DATA_FEED {
        string feed_id PK "FD001"
        string source_id FK
        string feed_name
        string format "CSV | JSON | XML"
        string frequency "Daily | Weekly | Monthly"
        datetime last_run
        int records_count
        string status "Success | Failed | In Progress"
    }

    INGESTION_ACTIVITY {
        string activity_id PK
        string feed_id FK
        string title
        string detail
        datetime executed_at
    }

    %% MODULE 04: DATA QUALITY & VALIDATION
    INTAKE_FILE {
        string file_name PK "Credit_Risk_Q4.csv"
        string feed_id FK
        int record_count
        string stage "Intake | Accuracy Validation"
        string owner_team
        datetime received_time
    }

    VALIDATION_RUN {
        string run_id PK "VR-210"
        string feed_id FK
        string file_name FK
        int passed_count
        int failed_count
        string stage
        string owner_team
        string status "In Progress | Passed | Failed"
        boolean ready_for_next_step
    }

    DQ_ISSUE {
        string issue_id PK "DQ001"
        string run_id FK
        string file_or_feed
        string owner_team
        string status "Correction Requested | Resolved"
        json history_timeline
    }

    REVALIDATION_REQUEST {
        string reval_id PK
        string run_id FK
        string issue_id FK
        string reason "Missing Field"
        string corrected_by
        string previous_failure_reason
        int attempt_number
        string status "Awaiting | Passed | Failed"
    }

    %% MODULE 05: BASEL IV CALCULATIONS
    CALCULATION_RESULT {
        string calculation_id PK "CALC-001"
        string validation_run_id FK
        string bank_name "HDFC Bank, ICICI Bank"
        string calc_type "RWA | Liquidity | Capital | Leverage"
        string reporting_period "Q4 2026"
        date business_date
        datetime execution_date
        string primary_result
        string status "Completed | Pending | Failed"
    }

    CALCULATION_LINE_ITEM {
        string item_id PK
        string calculation_id FK
        string risk_or_component "Credit | Market | Operational | CET1 | LCR"
        string exposure_type
        decimal exposure_amount
        decimal risk_weight_pct
        decimal calculated_value
    }

    %% MODULE 06: RECONCILIATION
    RECONCILIATION_RESULT {
        string risk_id PK "RSK002"
        string calculation_id FK
        string risk_type "CREDIT | MARKET | OPERATIONAL | LIQUIDITY"
        string metric "Credit RWA, Market RWA"
        string reporting_period
        decimal calculated_amount
        decimal reported_amount
        decimal variance_pct
        string status "MATCHED | UNMATCHED"
    }

    VARIANCE_RESULT {
        string variance_id PK
        string risk_id FK
        decimal current_amount
        decimal previous_amount
        decimal variance_pct
        decimal threshold_pct
        string severity "HIGH | MEDIUM | LOW"
        boolean is_breach
    }

    EXCEPTION_ITEM {
        string exception_id PK "EXC001"
        string risk_id FK
        string variance_id FK
        string metric
        string severity
        string status "OPEN | ASSIGNED | CLOSED"
        string assigned_owner
    }

    INVESTIGATION_CASE {
        string case_id PK "INV001"
        string exception_id FK
        string owner
        string status "INVESTIGATING | ROOT_CAUSE_IDENTIFIED | CLOSED"
        string root_cause_description
        string corrective_action
    }

    EVIDENCE_DOCUMENT {
        string document_id PK "DOC001"
        string case_id FK
        string exception_id FK
        string file_name
        string document_type
        string description
        string uploaded_by
        string status "PENDING | VERIFIED | REJECTED"
    }

    APPROVAL_CASE {
        string approval_id PK "APR001"
        string exception_id FK
        string case_id FK
        string stage "Risk Manager | Compliance | Finance | Committee"
        string status "PENDING | APPROVED | CLOSED"
        string decision "Approved | Rejected | Pending"
        string approver_name
        string comments
    }

    RECONCILIATION_AUDIT_LOG {
        string audit_id PK "AUD001"
        string module_name
        string user_name
        string action
        string reference_id "Exception / Case / Approval ID"
        string event_type "SUCCESS | WARNING | INFO"
        string status
        datetime timestamp
    }

    %% MODULE 07: REPORT MANAGEMENT
    GENERATED_REPORT {
        string generated_report_id PK "REG-CONS-001"
        string calculation_id FK
        string template_code FK
        string report_name
        string report_types "RWA, Liquidity, Capital"
        string banks
        string reporting_periods
        int record_count
        string status "Draft | Generated"
        datetime generated_at
    }

    WORKFLOW_REPORT {
        string report_code PK "REP-001"
        string generated_report_id FK
        string calendar_report_id FK
        string report_name
        string version "V1.0"
        string current_stage "Submitted | Risk | Finance | Compliance | Final | Published"
        string status "Draft | In Review | Published"
        datetime last_updated
    }

    WORKFLOW_STAGE_HISTORY {
        string history_id PK
        string report_code FK
        string stage_name
        string actor_user
        string action "Submitted | Approved | Rework"
        datetime action_date
    }

    %% MODULE 08: QUERY MANAGEMENT
    REPORT_QUERY {
        string query_id PK "QRY-2026-001"
        string report_code FK
        string raised_by_user_id FK
        string assigned_team "Risk | Finance | Compliance | Audit | Management"
        string priority "High | Medium | Low"
        string description
        string status "Open | In Progress | Closed"
        date created_date
    }

    ROLE ||--o{ USER : "assigned to"
    APP_MODULE ||--o{ SYSTEM_CONFIG : "configured by"
    REPORT_TEMPLATE ||--o{ REPORTING_CALENDAR : "schedules"
    USER ||--o{ AUDIT_TRAIL : "triggers"
    SOURCE_SYSTEM ||--o{ DATA_FEED : "supplies"
    DATA_FEED ||--o{ INGESTION_ACTIVITY : "logs"
    DATA_FEED ||--o{ INTAKE_FILE : "delivers"
    DATA_FEED ||--o{ VALIDATION_RUN : "validates"
    INTAKE_FILE ||--o{ VALIDATION_RUN : "undergoes"
    VALIDATION_RUN ||--o{ DQ_ISSUE : "raises"
    VALIDATION_RUN ||--o{ REVALIDATION_REQUEST : "triggers"
    DQ_ISSUE ||--o{ REVALIDATION_REQUEST : "resolved via"
    VALIDATION_RUN ||--o{ CALCULATION_RESULT : "feeds verified data to"
    CALCULATION_RESULT ||--|{ CALCULATION_LINE_ITEM : "composed of"
    CALCULATION_RESULT ||--o{ RECONCILIATION_RESULT : "reconciled by"
    RECONCILIATION_RESULT ||--o{ VARIANCE_RESULT : "evaluated in"
    RECONCILIATION_RESULT ||--o{ EXCEPTION_ITEM : "flags"
    VARIANCE_RESULT ||--o| EXCEPTION_ITEM : "generates on breach"
    EXCEPTION_ITEM ||--o| INVESTIGATION_CASE : "investigated by"
    INVESTIGATION_CASE ||--o{ EVIDENCE_DOCUMENT : "supported by"
    EXCEPTION_ITEM ||--o{ EVIDENCE_DOCUMENT : "links"
    INVESTIGATION_CASE ||--o| APPROVAL_CASE : "reviewed in"
    EXCEPTION_ITEM ||--o| APPROVAL_CASE : "closed by"
    APPROVAL_CASE ||--o{ RECONCILIATION_AUDIT_LOG : "records"
    CALCULATION_RESULT ||--o{ GENERATED_REPORT : "compiled into"
    REPORT_TEMPLATE ||--o{ GENERATED_REPORT : "formats"
    GENERATED_REPORT ||--o| WORKFLOW_REPORT : "submitted to"
    REPORTING_CALENDAR ||--o| WORKFLOW_REPORT : "tracks deadline for"
    WORKFLOW_REPORT ||--|{ WORKFLOW_STAGE_HISTORY : "tracks approvals in"
    WORKFLOW_REPORT ||--o{ REPORT_QUERY : "has queries"
    USER ||--o{ REPORT_QUERY : "raises"
```
