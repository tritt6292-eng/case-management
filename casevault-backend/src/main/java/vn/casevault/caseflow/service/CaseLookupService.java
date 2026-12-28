package vn.casevault.caseflow.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.AssigneeDirectory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.StatusTransitionRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * Du lieu tra cuu cho giao dien ho so: nut hanh dong hop le va danh sach nguoi phu trach.
 * Chi doc; viec chuyen trang thai that van do CaseWorkflowService kiem tra lai o may chu.
 */
@Service
@Transactional(readOnly = true)
public class CaseLookupService {

    private final CaseFileRepository cases;
    private final StatusTransitionRepository transitions;
    private final AssigneeDirectory assignees;
    private final AccessGuard guard;

    public CaseLookupService(CaseFileRepository cases, StatusTransitionRepository transitions,
                             AssigneeDirectory assignees, AccessGuard guard) {
        this.cases = cases;
        this.transitions = transitions;
        this.assignees = assignees;
        this.guard = guard;
    }

    /** Cac chuyen trang thai nguoi dung duoc phep lam ngay luc nay tren ho so (BR-02, quyen, BR-04). */
    public List<TransitionOption> transitionOptions(Long caseId, Actor actor) {
        CaseFile c = cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
        guard.require(actor, PermissionCodes.CASE_READ, AuditActions.VIEW_CASES, "CaseFile", caseId);
        CaseStatus from = c.getStatus();
        List<StatusTransition> rows = new ArrayList<>(transitions.findByFromStatus_Id(from.getId()));
        rows.sort(Comparator.comparingInt(t -> t.getToStatus().getSortOrder()));
        List<TransitionOption> options = new ArrayList<>();
        for (StatusTransition t : rows) {
            if (!allowed(c, t, actor)) {
                continue;
            }
            String to = t.getToStatus().getName();
            boolean reason = StatusNames.IN_PROGRESS.equals(to)
                    && (StatusNames.PENDING_REVIEW.equals(from.getName()) || StatusNames.CLOSED.equals(from.getName()));
            boolean needsAssignee = StatusNames.ASSIGNED.equals(to);
            options.add(new TransitionOption(t.getToStatus().getId(), to, reason, needsAssignee));
        }
        return options;
    }

    /** Tai khoan co the giao phu trach; chi nguoi co quyen sua ho so moi can danh sach nay. */
    public List<AssigneeOption> assigneeOptions(Actor actor) {
        guard.require(actor, PermissionCodes.CASE_EDIT, AuditActions.VIEW_CASES, "CaseFile", null);
        return assignees.listActive();
    }

    private static boolean allowed(CaseFile c, StatusTransition t, Actor actor) {
        if (t.getRequiredPermission() != null) {
            String code = t.getRequiredPermission().getCode();
            if (!actor.has(code)) {
                return false;
            }
            if (actor.isOwnOnly(code) && !c.isOwnedBy(actor.userId())) {
                return false;
            }
        }
        // BR-04: nguoi duyet khong duoc la nguoi phu trach cua chinh ho so do
        return !(StatusNames.APPROVED.equals(t.getToStatus().getName())
                && actor.userId() != null && actor.userId().equals(c.getAssigneeId()));
    }
}
