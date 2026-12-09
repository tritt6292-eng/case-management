package vn.casevault.caseflow.service;

import vn.casevault.security.Actor;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.security.PermissionCodes;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.Permission;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.repo.UserDirectory;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/**
 * SCRUM-325/346: phan cong nguoi phu trach va doi trang thai vu viec.
 *
 * Thu tu kiem tra (theo openapi.yaml): ho so ton tai (404) -> chuyen hop le (409 E05)
 * -> quyen (403 E04) -> dieu kien nghiep vu (400/403). Moi lan doi ghi dung mot ban ghi
 * lich su (BR-07) trong cung giao dich voi viec doi trang thai.
 */
@Service
public class CaseWorkflowService {

    private static final String AUDIT_ACTION = "CHANGE_STATUS";
    private static final String AUDIT_OBJECT = "CaseFile";

    private final CaseFileRepository cases;
    private final StatusTransitionService transitions;
    private final ProcessingHistoryRepository history;
    private final UserDirectory users;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public CaseWorkflowService(CaseFileRepository cases, StatusTransitionService transitions,
                               ProcessingHistoryRepository history, UserDirectory users,
                               AccessAuditLogger audit, Clock clock) {
        this.cases = cases;
        this.transitions = transitions;
        this.history = history;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Phan cong nguoi phu trach va chuyen Moi -> Da phan cong (BR-02).
     * Chi thuc hien duoc khi ho so dang o Moi vi bang chuyen chi co dong do (GD-06).
     */
    @Transactional
    public void assign(Long caseId, Long assigneeId, Actor actor) {
        CaseFile c = load(caseId);
        CaseStatus from = c.getStatus();
        CaseStatus assigned = transitions.statusByName(StatusNames.ASSIGNED);

        StatusTransition t = transitions.requireTransition(from, assigned);
        authorize(c, t, actor);

        if (assigneeId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E07);
        }
        if (!users.existsActive(assigneeId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }

        c.setAssigneeId(assigneeId);
        apply(c, from, assigned, HistoryActions.ASSIGN, "Người phụ trách: #" + assigneeId, actor);
    }

    /**
     * Doi nguoi phu trach khi ho so dang mo (frontend cho sua truong "Nguoi phu trach" trong form sua ho so).
     * Can quyen CASE_ASSIGN; ho so da dong thi 409 MSG-E12 (BR-05). Ghi mot ban ghi lich su (BR-07).
     */
    @Transactional
    public void reassign(Long caseId, Long assigneeId, Actor actor) {
        CaseFile c = load(caseId);
        if (!actor.has(PermissionCodes.CASE_ASSIGN)) {
            audit.record(actor.userId(), AuditActions.REASSIGN_CASE, AUDIT_OBJECT, c.getId(), AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
        if (c.isClosed()) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E12);
        }
        if (assigneeId == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E07);
        }
        if (!users.existsActive(assigneeId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        if (assigneeId.equals(c.getAssigneeId())) {
            return;
        }
        Long old = c.getAssigneeId();
        Instant now = Instant.now(clock);
        c.setAssigneeId(assigneeId);
        c.setUpdatedAt(now);
        cases.save(c);
        String oldName = old == null ? "(trống)" : users.findFullName(old).orElse("#" + old);
        String newName = users.findFullName(assigneeId).orElse("#" + assigneeId);
        history.save(new ProcessingHistory(c.getId(), actor.userId(), now, HistoryActions.REASSIGN,
                "Người phụ trách: \"" + oldName + "\" → \"" + newName + "\"", null, null));
        audit.record(actor.userId(), AuditActions.REASSIGN_CASE, AUDIT_OBJECT, c.getId(), AccessAuditLogger.SUCCESS);
    }

    /** Doi trang thai theo bang status_transitions (tru Moi -> Da phan cong, di qua assign()). */
    @Transactional
    public void changeStatus(Long caseId, Long toStatusId, String reason, Actor actor) {
        CaseFile c = load(caseId);
        CaseStatus from = c.getStatus();
        CaseStatus to = transitions.statusById(toStatusId);

        // Phan cong can nguoi phu trach nen khong di qua diem vao nay
        if (StatusNames.ASSIGNED.equals(to.getName())) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E05);
        }

        StatusTransition t = transitions.requireTransition(from, to);
        authorize(c, t, actor);
        checkBusinessRules(c, from, to, reason, actor);

        apply(c, from, to, HistoryActions.STATUS_CHANGE, normalize(reason), actor);
    }

    // ------------------------------------------------------------------

    private CaseFile load(Long caseId) {
        return cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
    }

    /** Quyen cua dong chuyen; neu la quyen ◐ thi ho so phai do minh tao hoac duoc giao. */
    private void authorize(CaseFile c, StatusTransition t, Actor actor) {
        Permission required = t.getRequiredPermission();
        if (required == null) {
            return;
        }
        String code = required.getCode();
        if (!actor.has(code)) {
            deny(c, actor);
        }
        if (actor.isOwnOnly(code) && !c.isOwnedBy(actor.userId())) {
            deny(c, actor);
        }
    }

    private void checkBusinessRules(CaseFile c, CaseStatus from, CaseStatus to, String reason, Actor actor) {
        String fromName = from.getName();
        String toName = to.getName();
        boolean hasReason = normalize(reason) != null;

        if (StatusNames.IN_PROGRESS.equals(toName)) {
            if (StatusNames.PENDING_REVIEW.equals(fromName) && !hasReason) {      // BR-08: tra ve bat buoc ly do
                throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E06);
            }
            if (StatusNames.CLOSED.equals(fromName) && !hasReason) {              // mo lai bat buoc ly do
                throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
            }
            if (c.getAssigneeId() == null) {                                      // BR-03
                throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E07);
            }
        }

        if (StatusNames.PENDING_REVIEW.equals(toName)                             // GD-08 (gia dinh BR-02)
                && history.countByCaseFileIdAndAction(c.getId(), HistoryActions.ADD_NOTE) == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_X01);
        }

        if (StatusNames.APPROVED.equals(toName)                                   // BR-04, GD-07: 403 MSG-E04
                && actor.userId().equals(c.getAssigneeId())) {
            deny(c, actor);
        }
    }

    private void apply(CaseFile c, CaseStatus from, CaseStatus to, String action, String content, Actor actor) {
        Instant now = Instant.now(clock);
        c.setStatus(to);
        c.setUpdatedAt(now);
        cases.save(c);
        history.save(new ProcessingHistory(c.getId(), actor.userId(), now, action, content, from.getId(), to.getId()));
        audit.record(actor.userId(), AUDIT_ACTION, AUDIT_OBJECT, c.getId(), AccessAuditLogger.SUCCESS);
    }

    private void deny(CaseFile c, Actor actor) {
        audit.record(actor.userId(), AUDIT_ACTION, AUDIT_OBJECT, c.getId(), AccessAuditLogger.DENIED);
        throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
    }

    private static String normalize(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
