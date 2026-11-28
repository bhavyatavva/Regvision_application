package com.regvision.basel4.workflow.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.configmgmt.dao.ReportRequestDAO;
import com.regvision.basel4.configmgmt.daoimpl.ReportRequestDAOImpl;
import com.regvision.basel4.configmgmt.entity.ReportRequest;
import com.regvision.basel4.reporting.dao.ReportAccessAssignmentDAO;
import com.regvision.basel4.reporting.dao.ReportDAO;
import com.regvision.basel4.reporting.daoimpl.ReportAccessAssignmentDAOImpl;
import com.regvision.basel4.reporting.daoimpl.ReportDAOImpl;
import com.regvision.basel4.reporting.entity.Report;
import com.regvision.basel4.reporting.entity.ReportAccessAssignment;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.workflow.dao.WorkflowApprovalDAO;
import com.regvision.basel4.workflow.dao.WorkflowAssignmentDAO;
import com.regvision.basel4.workflow.dao.WorkflowInstanceDAO;
import com.regvision.basel4.workflow.dao.WorkflowStageMasterDAO;
import com.regvision.basel4.workflow.dao.WorkflowTransitionHistoryDAO;
import com.regvision.basel4.workflow.daoimpl.WorkflowApprovalDAOImpl;
import com.regvision.basel4.workflow.daoimpl.WorkflowAssignmentDAOImpl;
import com.regvision.basel4.workflow.daoimpl.WorkflowInstanceDAOImpl;
import com.regvision.basel4.workflow.daoimpl.WorkflowStageMasterDAOImpl;
import com.regvision.basel4.workflow.daoimpl.WorkflowTransitionHistoryDAOImpl;
import com.regvision.basel4.workflow.entity.WorkflowApproval;
import com.regvision.basel4.workflow.entity.WorkflowAssignment;
import com.regvision.basel4.workflow.entity.WorkflowInstance;
import com.regvision.basel4.workflow.entity.WorkflowStageMaster;
import com.regvision.basel4.workflow.entity.WorkflowTransitionHistory;
import com.regvision.basel4.workflow.service.WorkflowService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class WorkflowServiceImpl implements WorkflowService {
    public static final String DEF_CODE = "BASEL_DAILY_REPORT";

    private final WorkflowStageMasterDAO stageDAO = new WorkflowStageMasterDAOImpl();
    private final WorkflowInstanceDAO instanceDAO = new WorkflowInstanceDAOImpl();
    private final WorkflowAssignmentDAO assignmentDAO = new WorkflowAssignmentDAOImpl();
    private final WorkflowApprovalDAO approvalDAO = new WorkflowApprovalDAOImpl();
    private final WorkflowTransitionHistoryDAO historyDAO = new WorkflowTransitionHistoryDAOImpl();
    private final ReportDAO reportDAO = new ReportDAOImpl();
    private final ReportRequestDAO requestDAO = new ReportRequestDAOImpl();
    private final ReportAccessAssignmentDAO accessDAO = new ReportAccessAssignmentDAOImpl();
    private final UserDAO userDAO = new UserDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public List<WorkflowStageMaster> listStages() {
        return stageDAO.findActiveByDefinition(DEF_CODE);
    }

    @Override
    public List<Map<String, Object>> listInstances() {
        List<WorkflowInstance> instances = instanceDAO.findAll();
        List<WorkflowStageMaster> stages = stageDAO.findActiveByDefinition(DEF_CODE);
        List<Map<String, Object>> out = new ArrayList<>(instances.size());
        for (WorkflowInstance wi : instances) {
            out.add(buildInstanceDto(wi, stages));
        }
        return out;
    }

    @Override
    public Map<String, Object> getInstanceDetail(long workflowInstanceId) {
        WorkflowInstance wi = instanceDAO.findById(workflowInstanceId)
            .orElseThrow(() -> new ValidationException("Workflow instance #" + workflowInstanceId + " not found."));
        return buildInstanceDto(wi, stageDAO.findActiveByDefinition(wi.getWorkflowDefinitionCode()));
    }

    @Override
    public Map<String, Object> initiateForReport(SessionUser actor, long reportId, String remarks, String ip) {
        Report report = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        if (!"GENERATED".equals(report.getReportStatus()) && !"REWORK_REQUIRED".equals(report.getReportStatus())) {
            throw new BusinessRuleException("Only GENERATED or REWORK_REQUIRED reports can be submitted for workflow approval. Current status: " + report.getReportStatus());
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long wiId = initiateOrResubmitInTransaction(conn, actor, report.getReportRequestId(), reportId, remarks);
                auditService.logInTransaction(
                    conn, actor, "REPORTING", "SUBMIT_WORKFLOW", "REPORTS",
                    String.valueOf(reportId), report.getReportStatus(), "IN_REVIEW",
                    "SUCCESS", "Submitted report " + report.getReportCode() + " into approval workflow #" + wiId, ip
                );
                conn.commit();
                return getInstanceDetail(wiId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to initiate workflow: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error initiating workflow: " + e.getMessage(), e);
        }
    }

    @Override
    public long initiateOrResubmitInTransaction(Connection conn, SessionUser actor, long reportRequestId, long reportId, String remarks) {
        List<WorkflowStageMaster> stages = stageDAO.findActiveByDefinition(DEF_CODE);
        if (stages.size() < 2) {
            throw new BusinessRuleException("Workflow definition " + DEF_CODE + " requires at least 2 active stages.");
        }
        WorkflowStageMaster prepStage = stages.get(0);
        WorkflowStageMaster firstApprovalStage = stages.get(1);
        ReportRequest req = requestDAO.findById(reportRequestId)
            .orElseThrow(() -> new ValidationException("Report Request #" + reportRequestId + " not found."));

        Optional<WorkflowInstance> existingActiveOpt = instanceDAO.findActiveByRequestId(conn, reportRequestId);
        long firstApprovalUserId = resolveAssigneeForRole(firstApprovalStage.getRoleCode(), actor.getUserId());

        if (existingActiveOpt.isPresent()) {
            WorkflowInstance existing = existingActiveOpt.get();
            if ("REWORK_REQUIRED".equals(existing.getWorkflowStatus())) {
                approvalDAO.resetAllToPending(conn, existing.getWorkflowInstanceId(), actor.getUserId());
                assignmentDAO.closeActiveAssignments(conn, existing.getWorkflowInstanceId(), "COMPLETED", "Resubmitted from rework", actor.getUserId());
                String msg = (remarks == null || remarks.trim().isEmpty()) ? "Resubmitted after rework" : remarks.trim();
                instanceDAO.updateState(
                    conn, existing.getWorkflowInstanceId(), "PENDING_APPROVAL",
                    firstApprovalStage.getStageId(), firstApprovalStage.getRoleId(), firstApprovalUserId,
                    msg, actor.getUserId()
                );
                createAssignment(conn, existing.getWorkflowInstanceId(), firstApprovalStage.getRoleId(), firstApprovalUserId, actor.getUserId());
                reportDAO.updateStatus(conn, reportId, "IN_REVIEW", actor.getUserId(), null, false);
                syncRequestBankStatus(conn, req, "RESUBMITTED", actor.getEmployeeId());
                notifyRoleUsers(firstApprovalStage.getRoleCode(), reportRequestId, "Report Resubmitted for Approval",
                    req.getReportName() + " has been resubmitted for " + firstApprovalStage.getStageName() + ".", existing.getWorkflowInstanceId());
                return existing.getWorkflowInstanceId();
            } else {
                // Cancel superseded active workflow instance so uq_workflow_instance_single_active permits a fresh run
                approvalDAO.cancelPendingForInstance(conn, existing.getWorkflowInstanceId(), actor.getUserId());
                assignmentDAO.closeActiveAssignments(conn, existing.getWorkflowInstanceId(), "CANCELLED", "Superseded by newer report submission", actor.getUserId());
                instanceDAO.updateState(
                    conn, existing.getWorkflowInstanceId(), "CANCELLED",
                    existing.getCurrentStageId(), existing.getAssignedRoleId(), existing.getAssignedUserId(),
                    "Superseded by report #" + reportId, actor.getUserId()
                );
            }
        }

        int nextVer = instanceDAO.findMaxVersionByRequestId(conn, reportRequestId) + 1;
        WorkflowInstance wi = new WorkflowInstance();
        wi.setReportRequestId(reportRequestId);
        wi.setWorkflowDefinitionCode(DEF_CODE);
        wi.setWorkflowVersion(nextVer);
        wi.setWorkflowStatus("INITIATED");
        wi.setCurrentStageId(prepStage.getStageId());
        wi.setAssignedRoleId(prepStage.getRoleId());
        wi.setAssignedUserId(actor.getUserId());
        wi.setDueDate(req.getDueDate());
        wi.setRemarks((remarks == null || remarks.trim().isEmpty()) ? "Submitted for regulatory approval" : remarks.trim());
        wi.setCreatedBy(actor.getUserId());
        wi.setUpdatedBy(actor.getUserId());
        wi = instanceDAO.create(conn, wi);

        // Advance from Preparation (stage 1) to Finance Certification (stage 2) so trigger logs INITIATED + ADVANCED
        instanceDAO.updateState(
            conn, wi.getWorkflowInstanceId(), "PENDING_APPROVAL",
            firstApprovalStage.getStageId(), firstApprovalStage.getRoleId(), firstApprovalUserId,
            "Routed to " + firstApprovalStage.getStageName(), actor.getUserId()
        );
        createAssignment(conn, wi.getWorkflowInstanceId(), firstApprovalStage.getRoleId(), firstApprovalUserId, actor.getUserId());

        int baseSeq = approvalDAO.findMaxSequenceForRequest(conn, reportRequestId);
        for (int i = 1; i < stages.size(); i++) {
            WorkflowStageMaster st = stages.get(i);
            WorkflowApproval ap = new WorkflowApproval();
            ap.setWorkflowInstanceId(wi.getWorkflowInstanceId());
            ap.setReportRequestId(reportRequestId);
            ap.setStageId(st.getStageId());
            ap.setSequenceNo(baseSeq + i);
            ap.setAssignedTo(resolveAssigneeForRole(st.getRoleCode(), actor.getUserId()));
            ap.setStatus("PENDING");
            ap.setCreatedBy(actor.getUserId());
            ap.setUpdatedBy(actor.getUserId());
            approvalDAO.create(conn, ap);
        }

        reportDAO.updateStatus(conn, reportId, "IN_REVIEW", actor.getUserId(), null, false);
        syncRequestBankStatus(conn, req, "IN_PROGRESS", actor.getEmployeeId());
        notifyRoleUsers(firstApprovalStage.getRoleCode(), reportRequestId, "Approval Action Required",
            req.getReportName() + " is awaiting " + firstApprovalStage.getStageName() + ".", wi.getWorkflowInstanceId());
        return wi.getWorkflowInstanceId();
    }

    @Override
    public Map<String, Object> approveStage(SessionUser actor, long workflowInstanceId, String comments, boolean publishImmediately, String ip) {
        WorkflowInstance wi = instanceDAO.findById(workflowInstanceId)
            .orElseThrow(() -> new ValidationException("Workflow instance #" + workflowInstanceId + " not found."));
        if (!"INITIATED".equals(wi.getWorkflowStatus()) && !"IN_PROGRESS".equals(wi.getWorkflowStatus()) && !"PENDING_APPROVAL".equals(wi.getWorkflowStatus())) {
            throw new BusinessRuleException("Workflow #" + workflowInstanceId + " is in status " + wi.getWorkflowStatus() + " and cannot be approved.");
        }

        List<WorkflowStageMaster> stages = stageDAO.findActiveByDefinition(wi.getWorkflowDefinitionCode());
        int currentIdx = findStageIndex(stages, wi.getCurrentStageId());
        WorkflowStageMaster currentStage = stages.get(currentIdx);

        if (!currentStage.getRoleCode().equalsIgnoreCase(actor.getRoleCode())) {
            throw new BusinessRuleException("Current stage '" + currentStage.getStageName() + "' requires role '" + currentStage.getRoleName() + "'.");
        }

        String note = (comments == null || comments.trim().isEmpty()) ? ("Approved at " + currentStage.getStageName()) : comments.trim();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (currentStage.getStageOrder() > 1) {
                    WorkflowApproval approval = approvalDAO.findByInstanceAndStage(conn, workflowInstanceId, currentStage.getStageId())
                        .orElseThrow(() -> new BusinessRuleException("Approval step not initialized for stage " + currentStage.getStageName()));
                    approvalDAO.recordDecision(conn, approval.getApprovalId(), "APPROVED", "APPROVED", actor.getUserId(), note);
                }

                assignmentDAO.closeActiveAssignments(conn, workflowInstanceId, "COMPLETED", note, actor.getUserId());
                Optional<Report> latestReportOpt = reportDAO.findLatestByRequestId(wi.getReportRequestId());
                ReportRequest req = requestDAO.findById(wi.getReportRequestId())
                    .orElseThrow(() -> new ValidationException("Report request not found."));

                if (currentIdx + 1 < stages.size()) {
                    WorkflowStageMaster nextStage = stages.get(currentIdx + 1);
                    long nextUserId = resolveAssigneeForRole(nextStage.getRoleCode(), actor.getUserId());
                    instanceDAO.updateState(
                        conn, workflowInstanceId, "PENDING_APPROVAL",
                        nextStage.getStageId(), nextStage.getRoleId(), nextUserId,
                        note, actor.getUserId()
                    );
                    createAssignment(conn, workflowInstanceId, nextStage.getRoleId(), nextUserId, actor.getUserId());
                    notifyRoleUsers(nextStage.getRoleCode(), wi.getReportRequestId(), "Report Ready for " + nextStage.getStageName(),
                        req.getReportName() + " cleared " + currentStage.getStageName() + " and awaits your review.", workflowInstanceId);
                } else {
                    // Terminal approval stage completed
                    instanceDAO.updateState(
                        conn, workflowInstanceId, "APPROVED",
                        currentStage.getStageId(), currentStage.getRoleId(), actor.getUserId(),
                        note, actor.getUserId()
                    );
                    if (latestReportOpt.isPresent()) {
                        Report rep = latestReportOpt.get();
                        reportDAO.updateStatus(conn, rep.getReportId(), "APPROVED", actor.getUserId(), null, false);
                        if (publishImmediately) {
                            instanceDAO.updateState(
                                conn, workflowInstanceId, "COMPLETED",
                                currentStage.getStageId(), currentStage.getRoleId(), actor.getUserId(),
                                "Published to regulatory portal", actor.getUserId()
                            );
                            reportDAO.updateStatus(conn, rep.getReportId(), "PUBLISHED", actor.getUserId(), null, false);
                            grantRegulatorPortalAccess(conn, rep.getReportId(), actor.getUserId());
                            syncRequestBankStatus(conn, req, "SUBMITTED", actor.getEmployeeId());
                            notifyRoleUsers("rr", wi.getReportRequestId(), "Published Basel IV Report Available",
                                rep.getReportName() + " (" + rep.getReportCode() + ") has been published for supervisory review.", rep.getReportId());
                        } else {
                            syncRequestBankStatus(conn, req, "COMPLETED", actor.getEmployeeId());
                        }
                    }
                }

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "APPROVE_STAGE", "WORKFLOW_INSTANCE",
                    String.valueOf(workflowInstanceId), currentStage.getStageName(),
                    publishImmediately && currentIdx + 1 >= stages.size() ? "PUBLISHED" : "APPROVED",
                    "SUCCESS", note, ip
                );
                conn.commit();
                return getInstanceDetail(workflowInstanceId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to approve workflow stage: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error approving workflow stage: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> sendToRework(SessionUser actor, long workflowInstanceId, String comments, String ip) {
        WorkflowInstance wi = instanceDAO.findById(workflowInstanceId)
            .orElseThrow(() -> new ValidationException("Workflow instance #" + workflowInstanceId + " not found."));
        if ("COMPLETED".equals(wi.getWorkflowStatus()) || "CANCELLED".equals(wi.getWorkflowStatus()) || "REJECTED".equals(wi.getWorkflowStatus())) {
            throw new BusinessRuleException("Workflow #" + workflowInstanceId + " cannot be sent to rework from status " + wi.getWorkflowStatus() + ".");
        }

        List<WorkflowStageMaster> stages = stageDAO.findActiveByDefinition(wi.getWorkflowDefinitionCode());
        int currentIdx = findStageIndex(stages, wi.getCurrentStageId());
        WorkflowStageMaster currentStage = stages.get(currentIdx);
        WorkflowStageMaster prepStage = stages.get(0);

        if (!currentStage.getRoleCode().equalsIgnoreCase(actor.getRoleCode()) && !"manager".equalsIgnoreCase(actor.getRoleCode())) {
            throw new BusinessRuleException("Current stage '" + currentStage.getStageName() + "' requires role '" + currentStage.getRoleName() + "' to return for rework.");
        }

        String reason = (comments == null || comments.trim().isEmpty()) ? ("Returned for rework from " + currentStage.getStageName()) : comments.trim();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (currentStage.getStageOrder() > 1) {
                    Optional<WorkflowApproval> apOpt = approvalDAO.findByInstanceAndStage(conn, workflowInstanceId, currentStage.getStageId());
                    if (apOpt.isPresent()) {
                        approvalDAO.recordDecision(conn, apOpt.get().getApprovalId(), "REJECTED", "REWORK", actor.getUserId(), reason);
                    }
                }
                assignmentDAO.closeActiveAssignments(conn, workflowInstanceId, "COMPLETED", reason, actor.getUserId());
                long prepUserId = resolveAssigneeForRole(prepStage.getRoleCode(), actor.getUserId());
                instanceDAO.updateState(
                    conn, workflowInstanceId, "REWORK_REQUIRED",
                    prepStage.getStageId(), prepStage.getRoleId(), prepUserId,
                    reason, actor.getUserId()
                );
                createAssignment(conn, workflowInstanceId, prepStage.getRoleId(), prepUserId, actor.getUserId());

                Optional<Report> latestReportOpt = reportDAO.findLatestByRequestId(wi.getReportRequestId());
                if (latestReportOpt.isPresent()) {
                    Report rep = latestReportOpt.get();
                    if ("IN_REVIEW".equals(rep.getReportStatus()) || "APPROVED".equals(rep.getReportStatus()) || "PUBLISHED".equals(rep.getReportStatus())) {
                        reportDAO.updateStatus(conn, rep.getReportId(), "REWORK_REQUIRED", actor.getUserId(), null, false);
                    }
                }
                ReportRequest req = requestDAO.findById(wi.getReportRequestId()).orElse(null);
                if (req != null) {
                    syncRequestBankStatus(conn, req, "REWORK_REQUIRED", actor.getEmployeeId());
                    notifyRoleUsers("rra", wi.getReportRequestId(), "Report Returned for Rework",
                        req.getReportName() + " was returned from " + currentStage.getStageName() + ": " + reason, workflowInstanceId);
                }

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "REWORK_WORKFLOW", "WORKFLOW_INSTANCE",
                    String.valueOf(workflowInstanceId), wi.getWorkflowStatus(), "REWORK_REQUIRED",
                    "SUCCESS", reason, ip
                );
                conn.commit();
                return getInstanceDetail(workflowInstanceId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to send workflow to rework: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error sending workflow to rework: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> rejectWorkflow(SessionUser actor, long workflowInstanceId, String comments, String ip) {
        WorkflowInstance wi = instanceDAO.findById(workflowInstanceId)
            .orElseThrow(() -> new ValidationException("Workflow instance #" + workflowInstanceId + " not found."));
        if ("COMPLETED".equals(wi.getWorkflowStatus()) || "CANCELLED".equals(wi.getWorkflowStatus()) || "REJECTED".equals(wi.getWorkflowStatus())) {
            throw new BusinessRuleException("Workflow #" + workflowInstanceId + " is already finalized (" + wi.getWorkflowStatus() + ").");
        }

        List<WorkflowStageMaster> stages = stageDAO.findActiveByDefinition(wi.getWorkflowDefinitionCode());
        int currentIdx = findStageIndex(stages, wi.getCurrentStageId());
        WorkflowStageMaster currentStage = stages.get(currentIdx);
        if (!currentStage.getRoleCode().equalsIgnoreCase(actor.getRoleCode()) && !"manager".equalsIgnoreCase(actor.getRoleCode())) {
            throw new BusinessRuleException("Current stage '" + currentStage.getStageName() + "' requires role '" + currentStage.getRoleName() + "' to reject.");
        }

        String reason = (comments == null || comments.trim().isEmpty()) ? ("Rejected at " + currentStage.getStageName()) : comments.trim();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (currentStage.getStageOrder() > 1) {
                    Optional<WorkflowApproval> apOpt = approvalDAO.findByInstanceAndStage(conn, workflowInstanceId, currentStage.getStageId());
                    if (apOpt.isPresent()) {
                        approvalDAO.recordDecision(conn, apOpt.get().getApprovalId(), "REJECTED", "REJECTED", actor.getUserId(), reason);
                    }
                }
                approvalDAO.cancelPendingForInstance(conn, workflowInstanceId, actor.getUserId());
                assignmentDAO.closeActiveAssignments(conn, workflowInstanceId, "CANCELLED", reason, actor.getUserId());
                instanceDAO.updateState(
                    conn, workflowInstanceId, "REJECTED",
                    currentStage.getStageId(), currentStage.getRoleId(), actor.getUserId(),
                    reason, actor.getUserId()
                );

                Optional<Report> latestReportOpt = reportDAO.findLatestByRequestId(wi.getReportRequestId());
                if (latestReportOpt.isPresent() && "IN_REVIEW".equals(latestReportOpt.get().getReportStatus())) {
                    reportDAO.updateStatus(conn, latestReportOpt.get().getReportId(), "REJECTED", actor.getUserId(), reason, false);
                }
                ReportRequest req = requestDAO.findById(wi.getReportRequestId()).orElse(null);
                if (req != null) {
                    syncRequestBankStatus(conn, req, "REJECTED", actor.getEmployeeId());
                    notifyRoleUsers("rra", wi.getReportRequestId(), "Report Workflow Rejected",
                        req.getReportName() + " was rejected at " + currentStage.getStageName() + ": " + reason, workflowInstanceId);
                }

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "REJECT_WORKFLOW", "WORKFLOW_INSTANCE",
                    String.valueOf(workflowInstanceId), wi.getWorkflowStatus(), "REJECTED",
                    "SUCCESS", reason, ip
                );
                conn.commit();
                return getInstanceDetail(workflowInstanceId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to reject workflow: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error rejecting workflow: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> resubmitWorkflow(SessionUser actor, long workflowInstanceId, String comments, String ip) {
        WorkflowInstance wi = instanceDAO.findById(workflowInstanceId)
            .orElseThrow(() -> new ValidationException("Workflow instance #" + workflowInstanceId + " not found."));
        if (!"REWORK_REQUIRED".equals(wi.getWorkflowStatus())) {
            throw new BusinessRuleException("Only REWORK_REQUIRED workflows can be resubmitted.");
        }
        Report rep = reportDAO.findLatestByRequestId(wi.getReportRequestId())
            .orElseThrow(() -> new ValidationException("No generated report found for this workflow."));
        return initiateForReport(actor, rep.getReportId(), comments, ip);
    }

    private void grantRegulatorPortalAccess(Connection conn, long reportId, long assignedBy) {
        for (User u : userDAO.findAll()) {
            if ("rr".equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                ReportAccessAssignment viewPerm = new ReportAccessAssignment();
                viewPerm.setReportId(reportId);
                viewPerm.setPermissionType("VIEW");
                viewPerm.setAssignedUserId(u.getUserId());
                viewPerm.setAssignmentStatus("ACTIVE");
                viewPerm.setAssignedBy(assignedBy);
                accessDAO.upsert(conn, viewPerm);

                ReportAccessAssignment expPerm = new ReportAccessAssignment();
                expPerm.setReportId(reportId);
                expPerm.setPermissionType("EXPORT");
                expPerm.setAssignedUserId(u.getUserId());
                expPerm.setAssignmentStatus("ACTIVE");
                expPerm.setAssignedBy(assignedBy);
                accessDAO.upsert(conn, expPerm);
            }
        }
    }

    private void syncRequestBankStatus(Connection conn, ReportRequest req, String newBankStatus, String actorCode) {
        if ("DRAFT".equals(req.getRegulatorStatus())) {
            req.setRegulatorStatus("ISSUED");
        }
        req.setBankStatus(newBankStatus);
        req.setUpdatedBy(actorCode);
        requestDAO.update(conn, req);
    }

    private void createAssignment(Connection conn, long workflowInstanceId, long roleId, long userId, long actorId) {
        WorkflowAssignment a = new WorkflowAssignment();
        a.setWorkflowInstanceId(workflowInstanceId);
        a.setAssignedRoleId(roleId);
        a.setAssignedUserId(userId);
        a.setCreatedBy(actorId);
        a.setUpdatedBy(actorId);
        assignmentDAO.create(conn, a);
    }

    private long resolveAssigneeForRole(String roleCode, long fallbackUserId) {
        for (User u : userDAO.findAll()) {
            if (roleCode.equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                return u.getUserId();
            }
        }
        return fallbackUserId;
    }

    private void notifyRoleUsers(String roleCode, long reportRequestId, String title, String message, long entityId) {
        for (User u : userDAO.findAll()) {
            if (roleCode.equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                try {
                    UserNotification n = new UserNotification();
                    n.setUserId(u.getUserId());
                    n.setReportRequestId(reportRequestId);
                    n.setNotificationType("WORKFLOW_TASK");
                    n.setNotificationTitle(title);
                    n.setNotificationMessage(message);
                    n.setPriority("HIGH");
                    n.setRelatedEntityType("WORKFLOW_INSTANCE");
                    n.setRelatedEntityId(entityId);
                    notificationDAO.create(n);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private int findStageIndex(List<WorkflowStageMaster> stages, long stageId) {
        for (int i = 0; i < stages.size(); i++) {
            if (stages.get(i).getStageId() == stageId) return i;
        }
        throw new ValidationException("Stage #" + stageId + " not found in workflow definition.");
    }

    private Map<String, Object> buildInstanceDto(WorkflowInstance wi, List<WorkflowStageMaster> stages) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("workflowInstanceId", wi.getWorkflowInstanceId());
        dto.put("reportRequestId", wi.getReportRequestId());
        dto.put("reportRequestCode", wi.getReportRequestCode());
        dto.put("reportName", wi.getReportName());
        dto.put("latestReportId", wi.getLatestReportId());
        dto.put("latestReportCode", wi.getLatestReportCode());
        dto.put("latestReportStatus", wi.getLatestReportStatus());
        dto.put("workflowDefinitionCode", wi.getWorkflowDefinitionCode());
        dto.put("workflowVersion", wi.getWorkflowVersion());
        dto.put("workflowStatus", wi.getWorkflowStatus());
        dto.put("currentStageId", wi.getCurrentStageId());
        dto.put("currentStageName", wi.getCurrentStageName());
        dto.put("currentStageOrder", wi.getCurrentStageOrder());
        dto.put("assignedRoleCode", wi.getAssignedRoleCode());
        dto.put("assignedRoleName", wi.getAssignedRoleName());
        dto.put("assignedUserName", wi.getAssignedUserName());
        dto.put("dueDate", wi.getDueDate() != null ? wi.getDueDate().toString() : null);
        dto.put("remarks", wi.getRemarks());
        dto.put("updatedAt", wi.getUpdatedAt() != null ? wi.getUpdatedAt().toString() : null);
        dto.put("stages", stages);

        List<WorkflowApproval> approvals = approvalDAO.findByInstanceId(wi.getWorkflowInstanceId());
        dto.put("approvals", approvals);

        List<WorkflowTransitionHistory> history = historyDAO.findByInstanceId(wi.getWorkflowInstanceId());
        dto.put("history", history);
        return dto;
    }
}
