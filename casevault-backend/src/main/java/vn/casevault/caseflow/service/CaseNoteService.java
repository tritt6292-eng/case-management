package vn.casevault.caseflow.service;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * UC-HIST-02 / FR-HIST-02: them ghi chu xu ly vao lich su. Ghi chu la mot dong processing_history
 * (action ADD_NOTE) nen khong sua, khong xoa duoc (FR-HIST-04, BR-09).
 * Quan trong cho quy trinh: gui duyet (Dang xu ly -> Cho duyet) yeu cau da co it nhat mot ghi chu (MSG-X01).
 * Thu tu kiem tra: ho so ton tai (404) -> quyen (403) -> ho so da dong (409, BR-05) -> noi dung (400).
 */
@Service
public class CaseNoteService {

    /** Gioi han do nhom chon (khop do dai mo ta ho so), chua co trong SRS. */
    public static final int MAX_LENGTH = 2000;

    private static final String OBJECT = "CaseFile";

    private final CaseFileRepository cases;
    private final CaseLockGuard lockGuard;
    private final AccessGuard guard;
    private final ProcessingHistoryRepository history;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public CaseNoteService(CaseFileRepository cases, CaseLockGuard lockGuard, AccessGuard guard,
                           ProcessingHistoryRepository history, AccessAuditLogger audit, Clock clock) {
        this.cases = cases;
        this.lockGuard = lockGuard;
        this.guard = guard;
        this.history = history;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void addNote(Long caseId, String content, Actor actor) {
        CaseFile c = cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
        guard.require(actor, PermissionCodes.CASE_NOTE, AuditActions.ADD_NOTE, OBJECT, caseId);
        lockGuard.assertEditable(c);
        if (actor.isOwnOnly(PermissionCodes.CASE_NOTE) && !c.isOwnedBy(actor.userId())) {
            audit.record(actor.userId(), AuditActions.ADD_NOTE, OBJECT, caseId, AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
        String text = content == null ? "" : content.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        history.save(new ProcessingHistory(c.getId(), actor.userId(), Instant.now(clock), HistoryActions.ADD_NOTE,
                text, null, null));
        audit.record(actor.userId(), AuditActions.ADD_NOTE, OBJECT, caseId, AccessAuditLogger.SUCCESS);
    }
}
