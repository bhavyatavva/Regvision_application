# REG VISION – Basel IV Regulatory Reporting System

Production-oriented Java Enterprise (Core Java 11, Jakarta Servlet 6.0, JDBC, PostgreSQL 14+, Maven WAR) web application for end-to-end Basel IV daily regulatory reporting, data ingestion, data quality validation, risk calculations, reconciliation, maker-checker approval workflows, supervisory report access, and query management.

---

## 1. Approved Technology Stack

- **Language & Runtime:** Java 11
- **Web Tier:** Jakarta Servlet API `6.0.0` (Apache Tomcat `10.1+`) — annotation-driven servlets & security filters
- **Persistence:** Pure JDBC (`org.postgresql:postgresql:42.7.4`), explicit transaction management, DAO / DAOImpl separation
- **JSON Serialization:** Gson (`com.google.code.gson:gson:2.11.0`)
- **Testing:** JUnit 5 (`org.junit.jupiter:junit-jupiter:5.11.0`)
- **Frontend:** Preserved HTML5, CSS3, FontAwesome, and modular Vanilla JS (`src/main/webapp/`) backed by `window.BTApi` (`js/api-client.js`) with graceful `file://` demo fallback
- **Build & Packaging:** Apache Maven (`war` packaging, Eclipse Dynamic Web / Maven project compatible)
- **Strict Exclusions:** Zero Spring Boot, Hibernate, JPA, or Lombok dependencies.

---

## 2. Project Structure

```text
regvision-basel4-maven/
├── pom.xml
├── README.md
├── .gitignore
├── database/
│   ├── 01_schema_fixed.sql          # 55 PostgreSQL tables, 13 PL/pgSQL functions & triggers
│   └── 02_seed_master_data.sql      # Idempotent master banks, roles, users, templates, rules & workflow stages
└── src/
    ├── main/
    │   ├── java/com/regvision/basel4/
    │   │   ├── common/              # DBConnection, JsonUtil, PasswordUtil, ChecksumUtil, CsvParserUtil, exceptions, DTOs
    │   │   ├── security/            # AuthFilter (session + multi-resource RBAC), PermissionMatrix
    │   │   ├── audit/               # Append-only AUDIT_TRAIL entity, DAO, Service, Servlet
    │   │   ├── useraccess/          # Authentication, Users, Roles, Notifications, Password policy/history
    │   │   ├── configmgmt/          # Modules, System Configuration, Report Templates, Reporting Calendar, Master codes
    │   │   ├── ingestion/           # Source Systems, Data Feeds, Schedules, File/API Uploads, Submission monitoring
    │   │   ├── validation/          # DQ Intake, Rule Engine, Issues, Revalidation, Reporting Readiness
    │   │   ├── calculations/        # RWA, Liquidity (LCR/NSFR), Capital Adequacy (CET1/Tier1/CAR), Leverage Ratio
    │   │   ├── reconciliation/      # Risk Reconciliation, Variances, Exceptions, Investigations, Evidence, Approval Closure
    │   │   ├── workflow/            # Sequential Maker-Checker Stage Orchestration (Preparation -> Finance -> Compliance -> Manager)
    │   │   ├── reporting/           # Report Generation, Versioning, Publishing, Access Grants, PDF/CSV/JSON Exports
    │   │   ├── queries/             # Supervisory Queries, Multi-part Evidence Attachments, Response Threads
    │   │   └── dashboard/           # Live Executive KPIs, Recent Activities & Reporting Deadlines
    │   ├── resources/
    │   │   └── db.properties        # Local PostgreSQL configuration (override via DB_URL / DB_USER / DB_PASSWORD)
    │   └── webapp/                  # Existing BaselTrack UI integrated with /api/* endpoints
    └── test/java/com/regvision/basel4/
        ├── common/util/             # ValidationUtilTest, PasswordUtilTest, CsvParserUtilTest
        ├── security/                # PermissionMatrixTest, Batch2PermissionMatrixTest
        ├── validation/              # CsvPayloadAndReadinessLogicTest
        ├── calculations/            # CalculationFormulasAndReadinessTest
        ├── reconciliation/          # ReconciliationApprovalClosureTest
        └── reporting/               # WorkflowSequentialApprovalAndReportTest
```

---

## 3. BRD Functional Requirement Mapping (FR-01 to FR-12)

| BRD ID | Functional Area | Backend Module & Servlets | PostgreSQL Tables |
|---|---|---|---|
| FR-01 | User Authentication & RBAC | `useraccess`, `security` (`/api/auth/*`, `/api/users/*`, `/api/roles/*`) | `USERS`, `ROLES`, `USER_SESSIONS`, `PASSWORD_POLICY`, `PASSWORD_HISTORY`, `USER_NOTIFICATIONS` |
| FR-02 | System Configuration & Master Data | `configmgmt` (`/api/config/*`) | `BANKS`, `MODULES`, `SYSTEM_CONFIGURATION`, `CODE_MASTER`, `RISK_METRIC_MASTER`, `REPORT_TEMPLATES`, `REPORT_TEMPLATE_VERSIONS`, `REPORT_REQUESTS` |
| FR-03 | Data Ingestion & Scheduling | `ingestion` (`/api/ingestion/*`) | `SOURCE_SYSTEMS`, `DATA_FEEDS`, `INGESTION_SCHEDULES`, `INGESTION_RUNS`, `DATA_SUBMISSIONS` |
| FR-04 | Data Quality & Validation | `validation` (`/api/dq/*`) | `DQ_FILE_REGISTRY`, `DQ_VALIDATION_RULES`, `DQ_VALIDATION_RUNS`, `DQ_VALIDATION_ISSUES`, `DQ_REVALIDATION_RUNS`, `DQ_REPORTING_READINESS`, `VALIDATED_RISK_INPUTS` |
| FR-05 | Basel IV Risk & Capital Calculations | `calculations` (`/api/calc/*`) | `CALCULATION_RESULTS`, `RWA_RESULTS`, `RWA_EXPOSURE_DETAILS`, `LIQUIDITY_RESULTS`, `CAPITAL_RESULTS`, `LEVERAGE_RESULTS` |
| FR-06 | Reconciliation & Variance Controls | `reconciliation` (`/api/reconciliation/risk`, `/variance`) | `RISK_RECONCILIATION_HEADER`, `RISK_RECONCILIATION_DETAILS`, `VARIANCE_ANALYSIS_HEADER`, `VARIANCE_ANALYSIS_DETAILS` |
| FR-07 | Exception, Investigation & Evidence | `reconciliation` (`/api/reconciliation/exceptions`, `/investigations`, `/evidence`, `/approvals`) | `EXCEPTION_MASTER`, `ROOT_CAUSE_MASTER`, `INVESTIGATION_CASE`, `EVIDENCE_DOCUMENT`, `APPROVAL_CASE` |
| FR-08 | Consolidated Report Generation & Export | `reporting` (`/api/reports/*`) | `REPORTS`, `REPORT_DETAILS`, `REPORT_EXPORTS` |
| FR-09 | Sequential Maker-Checker Workflow | `workflow` (`/api/workflow/*`) | `WORKFLOW_STAGE_MASTER`, `WORKFLOW_INSTANCE`, `WORKFLOW_ASSIGNMENT`, `WORKFLOW_APPROVAL`, `WORKFLOW_TRANSITION_HISTORY` |
| FR-10 | Supervisory Regulator Portal | `reporting` (`/api/reports?viewOnly=true`, `/publish`, `/access`) | `REPORTS`, `REPORT_ACCESS_ASSIGNMENT`, `USER_NOTIFICATIONS` |
| FR-11 | Supervisory Query Management | `queries` (`/api/queries/*`) | `QUERIES`, `QUERY_RESPONSES`, `EVIDENCE_DOCUMENT` |
| FR-12 | Executive Dashboard & Immutable Audit Trail | `dashboard` (`/api/dashboard/*`), `audit` (`/api/audit/*`) | `AUDIT_TRAIL` + cross-module aggregates |

---

## 4. PostgreSQL Database Setup (PostgreSQL 14+)

1. Create the database:
   ```sql
   CREATE DATABASE regvision_basel4;
   ```
2. Run schema and seed scripts in order:
   ```bash
   psql -U postgres -d regvision_basel4 -f database/01_schema_fixed.sql
   psql -U postgres -d regvision_basel4 -f database/02_seed_master_data.sql
   ```
3. Configure connection credentials in `src/main/resources/db.properties` or via environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`).

---

## 5. Eclipse Import & Apache Tomcat 10.1+ Deployment

1. **Import in Eclipse:** `File -> Import -> Maven -> Existing Maven Projects`, select `regvision-basel4-maven/`.
2. **Build WAR & Run Unit Tests:**
   ```bash
   mvn clean test package
   ```
   Output WAR: `target/regvision-basel4.war`
3. **Deploy to Apache Tomcat 10.1+ (Jakarta EE 10 / Java 11+):**
   - Copy `target/regvision-basel4.war` into `$TOMCAT_HOME/webapps/` (or run on Tomcat server inside Eclipse WTP).
   - Access the application at `http://localhost:8080/regvision-basel4/`.

---

## 6. Seeded User Accounts

All seeded users in `database/02_seed_master_data.sql` use password **`Basel@123`** (PBKDF2WithHmacSHA256 hashed in DB):

| Employee ID | Full Name | Role Code | Primary Responsibilities |
|---|---|---|---|
| `EMP1001` | Arjun Mehta | `superadmin` | Users, Roles, Modules, System Configuration, Audit Trail |
| `EMP1002` | Priya Nair | `regulatoryAdmin` | Report Templates, Reporting Calendar, Report Management |
| `EMP1003` | Karthik Raman | `doa` | Source Systems, Feeds, Schedules, File/API Ingestion |
| `EMP1004` | Divya Lakshmi | `dqa` | DQ Intake, Validation Results, Issues, Revalidation, Readiness |
| `EMP1005` | Rahul Sharma | `rra` | Calculation Review, Report Generation, Workflow Submission |
| `EMP1006` | Sneha Rao | `risk` | RWA/Liquidity/Capital/Leverage Calculations, Reconciliation & Exceptions |
| `EMP1007` | Mahendra Kumar | `finance` | Workflow Stage 2 Finance Certification Approval |
| `EMP1008` | Anita Desai | `compliance` | Workflow Stage 3 Compliance Review Approval |
| `EMP1009` | Vikram Singh | `manager` | Workflow Stage 4 Final Approval, Report Publication, Query Resolution |
| `EMP1010` | Meera Iyer | `auditor` | Read-Only Calculation, Published Reports & Audit Trail Oversight |
| `EMP1011` | Rohit Verma | `rr` | Supervisory Regulator Portal (View Published Reports, Raise & Track Queries) |
