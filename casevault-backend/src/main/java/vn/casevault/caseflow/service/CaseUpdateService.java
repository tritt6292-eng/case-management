package vn.casevault.caseflow.service;

import vn.casevault.security.PermissionCodes;

import vn.casevault.security.Actor;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseType;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.CaseTypeRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/**
 * SCRUM-398/409: sua ho so va ghi gia tri cu, gia tri moi vao lich su (FR-CASE-08).
 *
 * Thu tu: ho so ton tai (404) -> quyen (403) -> ho so da dong (409 MSG-E12) -> du lieu (400 MSG-E10).
 * Quyen kiem tra truoc de nguoi khong co quyen khong biet trang thai ho so.
 * Mot lan sua = mot ban ghi lich su liet ke moi truong da doi; khong co gi doi thi khong ghi gi.
 */
@Service
public class CaseUpdateService {

    static final int TITLE_MAX = 255;      // case_files.title VARCHAR(255)
    static final int PRIORITY_MAX = 20;    // case_files.priority VARCHAR(20)
    static final int DESCRIPTION_MAX = 2000;   // frontend: maxlength 2000

    private static final String AUDIT_ACTION = "UPDATE_CASE";
    private static final String AUDIT_OBJECT = "CaseFile";

    private final CaseFileRepository cases;
    private final CaseTypeRepository caseTypes;
    private final ProcessingHistoryRepository history;
    private final CaseLockGuard lockGuard;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public CaseUpdateService(CaseFileRepository cases, CaseTypeRepository caseTypes,
                             ProcessingHistoryRepository history, CaseLockGuard lockGuard,
                             AccessAuditLogger audit, Clock clock) {
        this.cases = cases;
        this.caseTypes = caseTypes;
        this.history = history;
        this.lockGuard = lockGuard;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void update(Long caseId, CaseUpdateCommand cmd, Actor actor) {
        CaseFile c = cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));

        authorize(c, actor);
        lockGuard.assertEditable(c);

        String title = trimToNull(cmd.title());
        // Mo ta la tuy chon (frontend: khong bat buoc), luu chuoi rong; uu tien khong co tren frontend nen de trong = giu nguyen
        String description = cmd.description() == null ? "" : cmd.description().trim();
        String priority = trimToNull(cmd.priority());
        if (priority == null) {
            priority = c.getPriority();
        }
        if (title == null || title.length() > TITLE_MAX
                || description.length() > DESCRIPTION_MAX
                || priority == null || priority.length() > PRIORITY_MAX
                || cmd.receivedDate() == null || cmd.caseTypeId() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        CaseType newType = caseTypes.findById(cmd.caseTypeId())
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10));

        List<String> changes = new ArrayList<>();
        addIfChanged(changes, "Tiêu đề", c.getTitle(), title);
        if (!Objects.equals(c.getCaseTypeId(), newType.getId())) {
            changes.add(line("Loại vụ việc", typeName(c.getCaseTypeId()), newType.getName()));
        }
        addIfChanged(changes, "Mô tả", c.getDescription(), description);
        if (!Objects.equals(c.getReceivedDate(), cmd.receivedDate())) {
            changes.add(line("Ngày tiếp nhận", String.valueOf(c.getReceivedDate()), String.valueOf(cmd.receivedDate())));
        }
        addIfChanged(changes, "Mức ưu tiên", c.getPriority(), priority);

        if (changes.isEmpty()) {
            return;   // khong co gi doi: khong ghi lich su, khong doi updated_at
        }

        Instant now = Instant.now(clock);
        c.setTitle(title);
        c.setCaseTypeId(newType.getId());
        c.setDescription(description);
        c.setReceivedDate(cmd.receivedDate());
        c.setPriority(priority);
        c.setUpdatedAt(now);
        cases.save(c);

        history.save(new ProcessingHistory(c.getId(), actor.userId(), now, HistoryActions.UPDATE,
                String.join("\n", changes), null, null));
        audit.record(actor.userId(), AUDIT_ACTION, AUDIT_OBJECT, c.getId(), AccessAuditLogger.SUCCESS);
    }

    // ------------------------------------------------------------------

    /** CASE_EDIT; neu la quyen ◐ thi ho so phai do minh tao hoac duoc giao (ma tran muc 7). */
    void authorize(CaseFile c, Actor actor) {
        boolean allowed = actor.has(PermissionCodes.CASE_EDIT)
                && (!actor.isOwnOnly(PermissionCodes.CASE_EDIT) || c.isOwnedBy(actor.userId()));
        if (!allowed) {
            audit.record(actor.userId(), AUDIT_ACTION, AUDIT_OBJECT, c.getId(), AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
    }

    private String typeName(Long typeId) {
        return caseTypes.findById(typeId).map(CaseType::getName).orElse("#" + typeId);
    }

    private static void addIfChanged(List<String> changes, String label, String oldValue, String newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            changes.add(line(label, oldValue, newValue));
        }
    }

    private static String line(String label, String oldValue, String newValue) {
        return label + ": " + quote(oldValue) + " → " + quote(newValue);
    }

    private static String quote(String value) {
        return value == null ? "(trống)" : "\"" + value + "\"";
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
