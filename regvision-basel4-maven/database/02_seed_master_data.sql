-- ==============================================================================
-- REG VISION - BASEL IV REGULATORY REPORTING SYSTEM
-- Master Seed Data (Idempotent) - Default demo password for EMP1001..EMP1011: Basel@123
-- ==============================================================================
BEGIN;

INSERT INTO BANKS (bank_code, bank_name, status, created_by)
VALUES
    ('REGV001', 'RegVision Global Bank', 'ACTIVE', 'SYSTEM')
ON CONFLICT (bank_code) DO NOTHING;

INSERT INTO ROLES (role_code, role_name, description, status, created_by)
VALUES
    ('superadmin', 'Super Admin', 'Manage users, roles and system configurations.', 'ACTIVE', 'SYSTEM'),
    ('doa', 'Data Operations Analyst', 'Monitor operational activities and data ingestion operations.', 'ACTIVE', 'SYSTEM'),
    ('dqa', 'Data Quality Analyst', 'Monitor data quality, validation rules, and readiness.', 'ACTIVE', 'SYSTEM'),
    ('rra', 'Regulatory Reporting Analyst', 'Generate and manage regulatory reports.', 'ACTIVE', 'SYSTEM'),
    ('risk', 'Risk Analyst', 'Monitor Basel IV risk calculations and reconciliation.', 'ACTIVE', 'SYSTEM'),
    ('finance', 'Finance Approver', 'Review and approve financial and capital reports.', 'ACTIVE', 'SYSTEM'),
    ('compliance', 'Compliance Officer', 'Review regulatory compliance activities and approvals.', 'ACTIVE', 'SYSTEM'),
    ('manager', 'Senior Manager', 'Monitor reporting progress, approvals, and report publication.', 'ACTIVE', 'SYSTEM'),
    ('regulatoryAdmin', 'Regulatory Admin', 'Manage regulatory templates and reporting calendars.', 'ACTIVE', 'SYSTEM'),
    ('rr', 'Regulatory Reviewer', 'Supervisory user reviewing published reports and raising queries.', 'ACTIVE', 'SYSTEM'),
    ('auditor', 'Auditor', 'Read-only oversight of calculations, approvals, and audit trails.', 'ACTIVE', 'SYSTEM')
ON CONFLICT (role_code) DO NOTHING;

INSERT INTO PASSWORD_POLICY (
    policy_scope, version_no, minimum_length, maximum_length,
    password_history_count, expiry_days, lockout_threshold, lockout_duration,
    status, created_by
)
SELECT 'DEFAULT', 1, 8, 64, 3, 90, 5, 15, 'ACTIVE', 'SYSTEM'
WHERE NOT EXISTS (
    SELECT 1 FROM PASSWORD_POLICY WHERE policy_scope = 'DEFAULT' AND version_no = 1
);

INSERT INTO USERS (
    role_id, bank_id, organizational_unit, data_access_scope, password_policy_id,
    username, full_name, email, mobile_number, password_hash,
    department, job_title, employee_code, session_timeout_minutes, status, created_by
)
SELECT
    r.role_id,
    b.bank_id,
    u.dept,
    'GLOBAL_ALL_BANKS',
    p.policy_id,
    u.username,
    u.full_name,
    LOWER(u.username) || '@baseltrack.com',
    u.mobile,
    '65536:cmVndmlzaW9uU2FsdDEyMzQ1Ng==:NHjdAIGDT7oQiGbwfpH8ecOZLVL8gtSJwP0fyISM6T8=',
    u.dept,
    r.role_name,
    u.username,
    30,
    'ACTIVE',
    'SYSTEM'
FROM (VALUES
    ('EMP1001', 'Arjun Mehta', 'superadmin', 'Platform Administration', '+91-9876501001'),
    ('EMP1002', 'Priya Nair', 'regulatoryAdmin', 'Regulatory Affairs', '+91-9876501002'),
    ('EMP1003', 'Karthik Raman', 'doa', 'Data Operations', '+91-9876501003'),
    ('EMP1004', 'Divya Lakshmi', 'dqa', 'Data Quality', '+91-9876501004'),
    ('EMP1005', 'Rahul Sharma', 'rra', 'Regulatory Reporting', '+91-9876501005'),
    ('EMP1006', 'Sneha Rao', 'risk', 'Risk Management', '+91-9876501006'),
    ('EMP1007', 'Mahendra Kumar', 'finance', 'Finance', '+91-9876501007'),
    ('EMP1008', 'Anita Desai', 'compliance', 'Compliance', '+91-9876501008'),
    ('EMP1009', 'Vikram Singh', 'manager', 'Senior Management', '+91-9876501009'),
    ('EMP1010', 'Meera Iyer', 'auditor', 'Internal Audit', '+91-9876501010'),
    ('EMP1011', 'Rohit Verma', 'rr', 'Regulatory Review', '+91-9876501011')
) AS u(username, full_name, role_code, dept, mobile)
JOIN ROLES r ON r.role_code = u.role_code
JOIN BANKS b ON b.bank_code = 'REGV001'
JOIN PASSWORD_POLICY p ON p.policy_scope = 'DEFAULT' AND p.version_no = 1
ON CONFLICT (username) DO NOTHING;

INSERT INTO PASSWORD_HISTORY (user_id, password_hash, policy_id)
SELECT u.user_id, u.password_hash, u.password_policy_id
FROM USERS u
WHERE NOT EXISTS (
    SELECT 1 FROM PASSWORD_HISTORY ph WHERE ph.user_id = u.user_id AND ph.password_hash = u.password_hash
);

INSERT INTO MODULES (module_code, module_name, module_description, status, created_by)
VALUES
    ('USER_ACCESS', 'User Management', 'Manage users, roles, sessions and RBAC permissions', 'ACTIVE', 'EMP1001'),
    ('CONFIGURATION', 'Configuration Management', 'Manage modules, templates, calendars, system parameters and audit trail', 'ACTIVE', 'EMP1001'),
    ('DATA_INGESTION', 'Data Ingestion', 'Source system registration, feeds, schedules and file intake', 'ACTIVE', 'EMP1001'),
    ('DATA_QUALITY', 'Data Quality & Validation', 'Validation rules, runs, failures, issues, revalidation and readiness', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'Basel IV Calculations', 'RWA, Liquidity (LCR/NSFR), Capital Adequacy and Leverage Ratio engines', 'ACTIVE', 'EMP1001'),
    ('RECONCILIATION', 'Reconciliation & Controls', 'Risk/GL reconciliation, variances, exceptions and evidence', 'ACTIVE', 'EMP1001'),
    ('REPORTING', 'Report Management', 'Report generation, maker-checker approvals, publication and regulator portal', 'ACTIVE', 'EMP1001'),
    ('QUERY_MGMT', 'Query Management', 'Supervisory queries, responses and evidence closure', 'ACTIVE', 'EMP1001')
ON CONFLICT (module_code) DO NOTHING;

INSERT INTO SYSTEM_CONFIGURATION (module_code, config_key, config_description, config_value, status, created_by)
VALUES
    ('USER_ACCESS', 'session.timeout.minutes', 'Session inactivity timeout duration in minutes', '30', 'ACTIVE', 'EMP1001'),
    ('USER_ACCESS', 'password.expiry.days', 'Password validity period for user accounts in days', '90', 'ACTIVE', 'EMP1001'),
    ('USER_ACCESS', 'auth.max.login_attempts', 'Maximum consecutive unsuccessful login attempts', '5', 'ACTIVE', 'EMP1001'),
    ('CONFIGURATION', 'audit.retention.days', 'Append-only audit trail retention period in days', '365', 'ACTIVE', 'EMP1001'),
    ('DATA_QUALITY', 'readiness.min.dq_score', 'Minimum DQ score threshold required for automated READY status', '95.00', 'ACTIVE', 'EMP1001'),
    ('DATA_QUALITY', 'readiness.block_on_critical', 'Automatically block readiness when critical validation failures occur', 'true', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'capital.min.cet1_ratio', 'Minimum Basel IV Common Equity Tier 1 ratio percentage', '4.50', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'capital.min.tier1_ratio', 'Minimum Basel IV Tier 1 Capital ratio percentage', '6.00', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'capital.min.car_ratio', 'Minimum Basel IV Total Capital Adequacy ratio percentage', '8.00', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'liquidity.min.lcr', 'Minimum Liquidity Coverage Ratio percentage', '100.00', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'liquidity.min.nsfr', 'Minimum Net Stable Funding Ratio percentage', '100.00', 'ACTIVE', 'EMP1001'),
    ('BASEL_CALC', 'leverage.min.ratio', 'Minimum Basel IV Leverage Ratio percentage', '3.00', 'ACTIVE', 'EMP1001')
ON CONFLICT (module_code, config_key) DO NOTHING;

INSERT INTO CODE_MASTER (code_master_type, code_master_code, code_master_value, status, created_by)
VALUES
    ('REGULATOR', 'RBI', 'Reserve Bank of India', 'ACTIVE', 'EMP1001'),
    ('REGULATOR', 'EBA', 'European Banking Authority', 'ACTIVE', 'EMP1001'),
    ('REGULATOR', 'PRA', 'Prudential Regulation Authority', 'ACTIVE', 'EMP1001'),
    ('REGULATOR', 'ECB', 'European Central Bank', 'ACTIVE', 'EMP1001'),
    ('SOURCE_TYPE', 'CORE_BANKING', 'Core Banking System', 'ACTIVE', 'EMP1001'),
    ('SOURCE_TYPE', 'TREASURY', 'Treasury Management', 'ACTIVE', 'EMP1001'),
    ('SOURCE_TYPE', 'RISK_ENGINE', 'Risk Analytics Engine', 'ACTIVE', 'EMP1001'),
    ('SOURCE_TYPE', 'GL_LEDGER', 'Finance / General Ledger', 'ACTIVE', 'EMP1001'),
    ('SUBMISSION_CHANNEL', 'SFTP', 'SFTP File Transfer', 'ACTIVE', 'EMP1001'),
    ('SUBMISSION_CHANNEL', 'REST_API', 'REST API Stream', 'ACTIVE', 'EMP1001'),
    ('SUBMISSION_CHANNEL', 'MANUAL_UPLOAD', 'Manual File Upload', 'ACTIVE', 'EMP1001'),
    ('SUBMISSION_CHANNEL', 'BATCH_ETL', 'Batch ETL Database Connector', 'ACTIVE', 'EMP1001')
ON CONFLICT (code_master_type, code_master_code) DO NOTHING;

INSERT INTO RISK_METRIC_MASTER (risk_code, risk_category, metric_code, metric_name, description, status, created_by)
VALUES
    ('RWA_TOTAL', 'RWA', 'BASEL4_RWA_TOTAL', 'Total Risk Weighted Assets', 'Sum of Credit, Market and Operational RWA', 'ACTIVE', 'EMP1001'),
    ('LCR_RATIO', 'LIQUIDITY', 'BASEL4_LCR_RATIO', 'Liquidity Coverage Ratio', 'HQLA divided by Net Cash Outflows', 'ACTIVE', 'EMP1001'),
    ('NSFR_RATIO', 'LIQUIDITY', 'BASEL4_NSFR_RATIO', 'Net Stable Funding Ratio', 'Available Stable Funding divided by Required Stable Funding', 'ACTIVE', 'EMP1001'),
    ('CAR_RATIO', 'CAPITAL', 'BASEL4_CAR_RATIO', 'Capital Adequacy Ratio', 'Total Capital divided by Total RWA', 'ACTIVE', 'EMP1001'),
    ('LEV_RATIO', 'LEVERAGE', 'BASEL4_LEV_RATIO', 'Basel Leverage Ratio', 'Tier 1 Capital divided by Total Exposure Measure', 'ACTIVE', 'EMP1001')
ON CONFLICT (risk_code) DO NOTHING;

INSERT INTO REPORT_TEMPLATES (
    template_code, template_name, template_content, description, latest_version, status, created_by
)
VALUES
    ('B4C_001', 'Capital Adequacy Ratio Template',
     'Capital Adequacy Ratio\n\nReporting Period: {{reporting_period}}\nRegulator: {{regulator}}\n\n1. CET1 Capital: {{cet1}}\n2. Tier 1 Capital: {{tier1}}\n3. Total Capital: {{total_capital}}\n4. RWA: {{rwa}}\n\nCapital Adequacy Ratio: {{car_percent}}%',
     'Minimum capital adequacy reporting template used for Basel IV regulatory submissions.', 'v1.4', 'ACTIVE', 'EMP1002'),
    ('B4C_002', 'Liquidity Coverage Ratio Template',
     'Liquidity Coverage Ratio\n\nReporting Period: {{reporting_period}}\nHigh Quality Liquid Assets: {{hqla}}\nNet Cash Outflows: {{net_cash_outflows}}\n\nLCR: {{lcr_percent}}%',
     'Liquidity coverage template for short-term liquid asset adequacy reporting.', 'v1.2', 'ACTIVE', 'EMP1002'),
    ('B4C_003', 'Operational Risk RWA Template',
     'Operational Risk RWA\n\nBusiness Indicator: {{business_indicator}}\nInternal Loss Multiplier: {{ilm}}\nOperational Risk RWA: {{op_risk_rwa}}',
     'Operational risk weighted asset estimation template for bank operations.', 'v1.0', 'INACTIVE', 'EMP1002'),
    ('B4C_004', 'Leverage Ratio Template',
     'Leverage Ratio\n\nTier 1 Capital: {{tier1_capital}}\nExposure Measure: {{exposure_measure}}\nLeverage Ratio: {{leverage_ratio}}%',
     'Template for leverage ratio monitoring and submission to regulators.', 'v2.0', 'ACTIVE', 'EMP1002')
ON CONFLICT (template_code) DO NOTHING;

INSERT INTO REPORT_TEMPLATE_VERSIONS (
    template_code, template_name, description, version_no, template_content,
    status, effective_from, effective_to, is_latest, created_by
)
VALUES
    ('B4C_001', 'Capital Adequacy Ratio Template',
     'Minimum capital adequacy reporting template used for Basel IV regulatory submissions.',
     'v1.4',
     'Capital Adequacy Ratio\n\nReporting Period: {{reporting_period}}\nRegulator: {{regulator}}\n\n1. CET1 Capital: {{cet1}}\n2. Tier 1 Capital: {{tier1}}\n3. Total Capital: {{total_capital}}\n4. RWA: {{rwa}}\n\nCapital Adequacy Ratio: {{car_percent}}%',
     'ACTIVE', '2026-01-01T00:00:00Z', NULL, TRUE, 'EMP1002'),
    ('B4C_002', 'Liquidity Coverage Ratio Template',
     'Liquidity coverage template for short-term liquid asset adequacy reporting.',
     'v1.2',
     'Liquidity Coverage Ratio\n\nReporting Period: {{reporting_period}}\nHigh Quality Liquid Assets: {{hqla}}\nNet Cash Outflows: {{net_cash_outflows}}\n\nLCR: {{lcr_percent}}%',
     'ACTIVE', '2026-01-01T00:00:00Z', NULL, TRUE, 'EMP1002'),
    ('B4C_003', 'Operational Risk RWA Template',
     'Operational risk weighted asset estimation template for bank operations.',
     'v1.0',
     'Operational Risk RWA\n\nBusiness Indicator: {{business_indicator}}\nInternal Loss Multiplier: {{ilm}}\nOperational Risk RWA: {{op_risk_rwa}}',
     'INACTIVE', '2026-01-01T00:00:00Z', NULL, TRUE, 'EMP1002'),
    ('B4C_004', 'Leverage Ratio Template',
     'Template for leverage ratio monitoring and submission to regulators.',
     'v2.0',
     'Leverage Ratio\n\nTier 1 Capital: {{tier1_capital}}\nExposure Measure: {{exposure_measure}}\nLeverage Ratio: {{leverage_ratio}}%',
     'ACTIVE', '2026-01-01T00:00:00Z', NULL, TRUE, 'EMP1002')
ON CONFLICT (template_code, version_no) DO NOTHING;

INSERT INTO REPORT_REQUESTS (
    bank_id, report_code, report_name, description, template_code, template_version,
    reporting_period, frequency, period_start, period_end, due_date, priority,
    instructions, regulator_status, bank_status, created_by
)
SELECT
    b.bank_id, r.code, r.name, r.descr, r.tpl_code, r.tpl_ver,
    r.period, r.freq, r.pstart, r.pend, r.due_dt, r.prio,
    r.instr, r.reg_status, r.bk_status, 'EMP1002'
FROM (VALUES
    ('REP-001', 'Capital Adequacy Ratio', 'Monthly Basel IV Capital Adequacy submission', 'B4C_001', 'v1.4', 'Oct-2026', 'MONTHLY', DATE '2026-10-01', DATE '2026-10-31', DATE '2026-11-15', 'HIGH', 'Submit certified CET1, Tier 1, and CAR schedules.', 'UNDER_REVIEW', 'IN_PROGRESS'),
    ('REP-002', 'Liquidity Coverage Ratio', 'Monthly LCR reporting obligation', 'B4C_002', 'v1.2', 'Oct-2026', 'MONTHLY', DATE '2026-10-01', DATE '2026-10-31', DATE '2026-11-18', 'HIGH', 'Provide daily HQLA and net cash outflow summary.', 'ACKNOWLEDGED', 'COMPLETED'),
    ('REP-004', 'Leverage Ratio Report', 'Quarterly Basel IV Leverage Ratio disclosure', 'B4C_004', 'v2.0', 'Q3-2026', 'QUARTERLY', DATE '2026-07-01', DATE '2026-09-30', DATE '2026-11-10', 'CRITICAL', 'Submit Tier 1 leverage exposure breakdown.', 'ISSUED', 'IN_PROGRESS'),
    ('REP-005', 'COREP Capital & Exposure Return', 'Quarterly supervisory COREP package', 'B4C_001', 'v1.4', 'Q3-2026', 'QUARTERLY', DATE '2026-07-01', DATE '2026-09-30', DATE '2026-11-25', 'MEDIUM', 'Complete full COREP capital adequacy package.', 'ACCEPTED', 'ACCEPTED')
) AS r(code, name, descr, tpl_code, tpl_ver, period, freq, pstart, pend, due_dt, prio, instr, reg_status, bk_status)
JOIN BANKS b ON b.bank_code = 'REGV001'
ON CONFLICT (report_code) DO NOTHING;

INSERT INTO SOURCE_SYSTEMS (bank_id, source_code, source_name, source_type, submission_channel, status, created_by)
SELECT b.bank_id, s.code, s.name, s.stype, s.channel, s.status, 'EMP1003'
FROM (VALUES
    ('SRC001', 'Core Banking System', 'CORE_BANKING', 'BATCH_ETL', 'ACTIVE'),
    ('SRC002', 'Loan Management System', 'RISK_ENGINE', 'REST_API', 'ACTIVE'),
    ('SRC003', 'Treasury Management', 'TREASURY', 'SFTP', 'ACTIVE'),
    ('SRC004', 'Finance System', 'GL_LEDGER', 'MANUAL_UPLOAD', 'INACTIVE')
) AS s(code, name, stype, channel, status)
JOIN BANKS b ON b.bank_code = 'REGV001'
ON CONFLICT (source_code) DO NOTHING;

INSERT INTO DATA_FEEDS (source_id, feed_code, feed_name, feed_format, frequency, status, created_by)
SELECT ss.source_id, f.code, f.name, f.fmt, f.freq, 'ACTIVE', 'EMP1003'
FROM (VALUES
    ('SRC001', 'FD001', 'Customer & Credit RWA Feed', 'CSV', 'DAILY'),
    ('SRC002', 'FD002', 'Loan Exposure Feed', 'CSV', 'DAILY'),
    ('SRC003', 'FD003', 'Treasury Liquidity Feed', 'CSV', 'DAILY'),
    ('SRC004', 'FD004', 'Financial Capital Balances Feed', 'CSV', 'DAILY'),
    ('SRC001', 'FD005', 'Leverage Exposure Feed', 'CSV', 'WEEKLY')
) AS f(src_code, code, name, fmt, freq)
JOIN SOURCE_SYSTEMS ss ON ss.source_code = f.src_code
ON CONFLICT (feed_code) DO NOTHING;

INSERT INTO INGESTION_SCHEDULES (feed_id, schedule_expression, time_zone, next_expected_at, status, created_by)
SELECT df.feed_id, '0 2 * * *', 'UTC', CURRENT_TIMESTAMP + INTERVAL '1 day', 'ACTIVE', 'EMP1003'
FROM DATA_FEEDS df
WHERE df.feed_code IN ('FD001', 'FD002', 'FD003', 'FD004', 'FD005')
ON CONFLICT (feed_id, schedule_expression) DO NOTHING;

INSERT INTO DQ_VALIDATION_RULES (
    rule_code, rule_name, rule_type, rule_category, execution_priority, severity,
    validation_logic, effective_from, status, created_by
)
VALUES
    ('DQ-COMP-001', 'Mandatory Risk Domain Check', 'SCHEMA_CHECK', 'COMPLETENESS', 10, 'CRITICAL',
     'required:risk_domain,currency_code,business_date', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-COMP-002', 'Domain Mandatory Fields Check', 'COMPLETENESS_CHECK', 'COMPLETENESS', 20, 'CRITICAL',
     'domain_required_fields', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-VAL-003', 'ISO Currency Code Validation', 'FORMAT_CHECK', 'VALIDITY', 30, 'HIGH',
     'regex:currency_code:^[A-Z]{3}$', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-ACC-004', 'Non-Negative Monetary Amounts', 'RANGE_CHECK', 'ACCURACY', 40, 'CRITICAL',
     'non_negative:exposure_amount,collateral_amount,hqla,total_cash_outflows,total_cash_inflows,available_stable_funding,required_stable_funding,cet1_capital,additional_tier1_capital,tier2_capital,on_balance_sheet_exposure,off_balance_sheet_exposure,derivative_exposure,sft_exposure', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-ACC-005', 'Risk Weight Bounds Check', 'RANGE_CHECK', 'ACCURACY', 50, 'HIGH',
     'range:risk_weight:0:12.5', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-UNIQ-006', 'Duplicate Exposure ID Check', 'DUPLICATE_CHECK', 'UNIQUENESS', 60, 'MEDIUM',
     'unique_within_file:exposure_id', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004'),
    ('DQ-CONS-007', 'Business Date ISO Format Check', 'FORMAT_CHECK', 'CONSISTENCY', 70, 'HIGH',
     'iso_date:business_date', '2026-01-01T00:00:00Z', 'ACTIVE', 'EMP1004')
ON CONFLICT (rule_code, effective_from) DO NOTHING;

INSERT INTO WORKFLOW_STAGE_MASTER (
    workflow_definition_code, stage_name, stage_order,
    role_id, status, created_by, updated_by
)
SELECT
    'BASEL_DAILY_REPORT', s.name, s.seq, r.role_id, 'ACTIVE', u.user_id, u.user_id
FROM (VALUES
    ('Report Preparation', 1, 'rra'),
    ('Finance Certification', 2, 'finance'),
    ('Compliance Review', 3, 'compliance'),
    ('Senior Manager Publication Approval', 4, 'manager')
) AS s(name, seq, role_code)
JOIN ROLES r ON r.role_code = s.role_code
JOIN USERS u ON u.username = 'EMP1001'
ON CONFLICT (workflow_definition_code, stage_name) DO NOTHING;

INSERT INTO ROOT_CAUSE_MASTER (
    root_cause_code, root_cause_type, root_cause_name, description, status, created_by
)
VALUES
    ('RC_DATA_GAP', 'DATA_QUALITY', 'Source Data Completeness Gap', 'Missing or delayed source feed attributes impacting risk aggregation.', 'ACTIVE', 'EMP1001'),
    ('RC_MAPPING_ERR', 'MAPPING', 'Exposure / GL Mapping Discrepancy', 'Misalignment between source exposure classification and regulatory reporting line.', 'ACTIVE', 'EMP1001'),
    ('RC_MODEL_PARAM', 'MODEL', 'Risk Weight / Parameter Variance', 'Difference in applied risk weight, CCF, or haircut parameter across runs.', 'ACTIVE', 'EMP1001'),
    ('RC_GL_TIMING', 'TIMING', 'Cut-off & Posting Timing Difference', 'Intraday or period-end ledger cut-off timing mismatch between core systems and GL.', 'ACTIVE', 'EMP1001'),
    ('RC_MANUAL_ADJ', 'ADJUSTMENT', 'Late Manual / Treasury Adjustment', 'Post-extraction treasury or capital adjustment not reflected in prior snapshot.', 'ACTIVE', 'EMP1001')
ON CONFLICT (root_cause_code) DO NOTHING;

COMMIT;
