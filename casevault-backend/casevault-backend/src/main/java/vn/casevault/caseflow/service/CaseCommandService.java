package vn.casevault.caseflow.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.CaseType;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.CaseStatusRepository;
import vn.casevault.caseflow.repo.CaseTypeRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.repo.UserDirectory;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * Tao va sua ho so theo dung form cua frontend (tieu de, loai vu viec, trang thai, nguoi phu trach, ngay tiep nhan, mo ta).
 *
 * Frontend cho chon trang thai va nguoi phu trach tu do trong form; backend van giu quy trinh sau trang thai (BR-02..BR-08):
 *  - Tao moi luon bat dau o "Mới"; gui trang thai khac thi 409 MSG-E05.
 *  - Sua: truong thong tin di qua CaseUpdateService; doi nguoi phu trach di qua reassign(); doi trang thai di qua
 *    assign()/changeStatus() nen chi chuyen duoc theo bang status_transitions, dung quyen, dung dieu kien.
 *  - Ho so da dong chi cho mo lai (chuyen trang thai); sua truong khac thi 409 MSG-E12 (BR-05).
 * Thu tu kiem tra: 404 -> quyen 403 -> da dong 409 -> du lieu 400 -> chuyen trang thai.
 * Loai vu viec la chu tu do tren frontend: chua co thi tao moi vao case_types.
 */
@Service
public class CaseCommandService {

    static final int TITLE_MAX = 180;       // frontend: maxlength 180
    static final int CATEGORY_MAX = 80;     // frontend: maxlength 80
    static final String DEFAULT_PRIORITY = "Trung bình";   // frontend khong co muc uu tien

    private static final String OBJECT = "CaseFile";

    /** Ket qua tao/sua: ma noi bo va ma vu viec hien thi. */
    public record Saved(Long id, String code) {
    }

    private final CaseFileRepository cases;
    private final CaseTypeRepository caseTypes;
    private final CaseStatusRepository statuses;
    private final ProcessingHistoryRepository history;
    private final UserDirectory users;
    private final CaseUpdateService updates;
    private final CaseWorkflowService workflow;
    private final CaseLockGuard lockGuard;
    private final CaseCodeGenerator codes;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public CaseCommandService(CaseFileRepository cases, CaseTypeRepository caseTypes, CaseStatusRepository statuses,
                              ProcessingHistoryRepository history, UserDirectory users, CaseUpdateService updates,
                              CaseWorkflowService workflow, CaseLockGuard lockGuard, CaseCodeGenerator codes,
                              AccessAuditLogger audit, Clock clock) {
        this.cases = cases;
        this.caseTypes = caseTypes;
        this.statuses = statuses;
        this.history = history;
        this.users = users;
        this.updates = updates;
        this.workflow = workflow;
        this.lockGuard = lockGuard;
        this.codes = codes;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Saved create(CaseSaveCommand cmd, Actor actor) {
        if (!actor.has(PermissionCodes.CASE_EDIT)) {
            audit.record(actor.userId(), AuditActions.CREATE_CASE, OBJECT, null, AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
        String title = trimToNull(cmd.title());
        String category = trimToNull(cmd.category());
        String description = cmd.description() == null ? "" : cmd.description().trim();
        validate(title, category, cmd.created(), description);

        String status = trimToNull(cmd.status());
        if (status != null && !StatusNames.NEW.equals(status)) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E05);   // ho so moi luon o "Mới"
        }
        Long assigneeId = null;
        String assigneeName = trimToNull(cmd.assignee());
        if (assigneeName != null) {
            assigneeId = users.findActiveIdByFullName(assigneeName)
                    .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10));
        }

        CaseStatus statusNew = statuses.findByName(StatusNames.NEW)
                .orElseThrow(() -> new IllegalStateException("Thiếu trạng thái trong case_statuses: " + StatusNames.NEW));
        CaseType type = findOrCreateType(category);

        Instant now = Instant.now(clock);
        CaseFile c = new CaseFile(null, codes.next(), statusNew, assigneeId, actor.userId());
        c.setTitle(title);
        c.setCaseTypeId(type.getId());
        c.setDescription(description);
        c.setReceivedDate(cmd.created());
        c.setPriority(DEFAULT_PRIORITY);
        c.setUpdatedAt(now);
        CaseFile saved = cases.save(c);

        history.save(new ProcessingHistory(saved.getId(), actor.userId(), now, HistoryActions.CREATE,
                "Tạo hồ sơ " + saved.getCaseCode(), null, statusNew.getId()));
        audit.record(actor.userId(), AuditActions.CREATE_CASE, OBJECT, saved.getId(), AccessAuditLogger.SUCCESS);
        return new Saved(saved.getId(), saved.getCaseCode());
    }

    @Transactional
    public Saved update(Long caseId, CaseSaveCommand cmd, Actor actor) {
        CaseFile c = cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
        updates.authorize(c, actor);   // 403 + nhat ky DENIED

        String title = trimToNull(cmd.title());
        String category = trimToNull(cmd.category());
        String description = cmd.description() == null ? "" : cmd.description().trim();
        String assigneeName = trimToNull(cmd.assignee());
        String targetStatus = trimToNull(cmd.status());

        boolean fieldsChanged = !Objects.equals(title, c.getTitle())
                || category == null || !category.equalsIgnoreCase(typeName(c.getCaseTypeId()))
                || !description.equals(c.getDescription())
                || !Objects.equals(cmd.created(), c.getReceivedDate());
        String currentAssignee = c.getAssigneeId() == null ? null : users.findFullName(c.getAssigneeId()).orElse(null);
        boolean assigneeChanged = assigneeName != null && !assigneeName.equalsIgnoreCase(currentAssignee);
        boolean statusChanged = targetStatus != null && !targetStatus.equals(c.getStatus().getName());

        if (fieldsChanged || assigneeChanged) {
            lockGuard.assertEditable(c);   // ho so da dong: 409 MSG-E12; chi mo lai (doi trang thai) moi duoc
        }
        if (fieldsChanged) {
            validate(title, category, cmd.created(), description);
        }
        CaseStatus target = null;
        if (statusChanged) {
            target = statuses.findByName(targetStatus)
                    .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10));
        }
        Long newAssigneeId = null;
        if (assigneeChanged) {
            newAssigneeId = users.findActiveIdByFullName(assigneeName)
                    .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10));
        }

        if (fieldsChanged) {
            CaseType type = findOrCreateType(category);
            updates.update(caseId, new CaseUpdateCommand(title, type.getId(), description, cmd.created(), null), actor);
        }
        boolean toAssigned = target != null && StatusNames.ASSIGNED.equals(target.getName());
        if (assigneeChanged && !toAssigned) {
            workflow.reassign(caseId, newAssigneeId, actor);
        }
        if (target != null) {
            if (toAssigned) {
                workflow.assign(caseId, newAssigneeId != null ? newAssigneeId : c.getAssigneeId(), actor);
            } else {
                workflow.changeStatus(caseId, target.getId(), cmd.reason(), actor);
            }
        }
        return new Saved(c.getId(), c.getCaseCode());
    }

    // ------------------------------------------------------------------

    private void validate(String title, String category, LocalDate created, String description) {
        if (title == null || title.length() > TITLE_MAX
                || category == null || category.length() > CATEGORY_MAX
                || created == null || created.isAfter(LocalDate.now(clock))   // frontend: ngay khong o tuong lai
                || description.length() > CaseUpdateService.DESCRIPTION_MAX) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
    }

    private CaseType findOrCreateType(String name) {
        return caseTypes.findFirstByNameIgnoreCase(name).orElseGet(() -> caseTypes.save(new CaseType(null, name)));
    }

    private String typeName(Long typeId) {
        return caseTypes.findById(typeId).map(CaseType::getName).orElse("");
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
