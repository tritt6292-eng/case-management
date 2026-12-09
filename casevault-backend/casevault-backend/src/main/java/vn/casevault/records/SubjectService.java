package vn.casevault.records;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.Dates;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * Man hinh Doi tuong. Xem can RECORD_READ, tao/sua can RECORD_WRITE; giay to dinh danh va dia chi chi hien day du
 * cho nguoi co SENSITIVE_READ (nguoi khac thay dang che). Trung giay to dinh danh thi canh bao 409 MSG-X09 va chi luu
 * khi gui lai voi confirmDuplicate = true (frontend: bam Luu lan hai).
 */
@Service
public class SubjectService {

    static final int NAME_MAX = 255;
    static final int ID_MAX = 50;
    static final int ADDRESS_MAX = 500;
    static final int NOTE_MAX = 2000;
    private static final String OBJECT = "Subject";

    private final SubjectStore store;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public SubjectService(SubjectStore store, AccessGuard guard, AccessAuditLogger audit, Clock clock) {
        this.store = store;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<SubjectListItem> list(String keyword, String type, int page, int size, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_READ, AuditActions.VIEW_SUBJECTS, OBJECT, null);
        PageResult.requireValid(page, size);
        return store.search(keyword, actor.has(PermissionCodes.SENSITIVE_READ), type, page, size);
    }

    @Transactional(readOnly = true)
    public SubjectDetail get(Long id, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_READ, AuditActions.VIEW_SUBJECTS, OBJECT, id);
        SubjectRow r = store.findById(id).orElseThrow(SubjectService::notFound);
        boolean sensitive = actor.has(PermissionCodes.SENSITIVE_READ);
        return new SubjectDetail(r.id(), r.type(), r.name(), r.birth(),
                RecordLabels.mask(r.idn(), sensitive), RecordLabels.mask(r.addr(), sensitive), r.note(),
                store.casesOf(id), store.vehiclesOf(id));
    }

    @Transactional
    public Long create(SubjectInput in, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.CREATE_SUBJECT, OBJECT, null);
        SubjectRow row = validate(in, null);
        checkDuplicate(row.idn(), null, in.confirmDuplicate());
        Long id = store.insert(row, Instant.now(clock));
        audit.record(actor.userId(), AuditActions.CREATE_SUBJECT, OBJECT, id, AccessAuditLogger.SUCCESS);
        return id;
    }

    @Transactional
    public void update(Long id, SubjectInput in, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.UPDATE_SUBJECT, OBJECT, id);
        SubjectRow existing = store.findById(id).orElseThrow(SubjectService::notFound);
        SubjectRow row = validate(in, existing);
        checkDuplicate(row.idn(), id, in.confirmDuplicate());
        store.update(id, row, Instant.now(clock));
        audit.record(actor.userId(), AuditActions.UPDATE_SUBJECT, OBJECT, id, AccessAuditLogger.SUCCESS);
    }

    // ------------------------------------------------------------------

    /** existing != null: gia tri che gui lai nguyen dang che nghia la "giu nguyen". */
    private SubjectRow validate(SubjectInput in, SubjectRow existing) {
        String type = trimToNull(in.type());
        String name = trimToNull(in.name());
        LocalDate birth = Dates.parseOrNull(in.birth());
        String idn = keepIfMasked(trimToNull(in.idn()), existing == null ? null : existing.idn(), existing != null);
        String addr = keepIfMasked(trimToNull(in.addr()), existing == null ? null : existing.addr(), existing != null);
        String note = trimToNull(in.note());
        if (type == null || !RecordLabels.SUBJECT_TYPES.contains(type)
                || name == null || name.length() > NAME_MAX
                || (birth != null && birth.isAfter(LocalDate.now(clock)))
                || (idn != null && idn.length() > ID_MAX)
                || (addr != null && addr.length() > ADDRESS_MAX)
                || (note != null && note.length() > NOTE_MAX)
                || RecordLabels.MASK.equals(idn) || RecordLabels.MASK.equals(addr)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        return new SubjectRow(existing == null ? null : existing.id(), type, name, birth, idn, addr, note);
    }

    private void checkDuplicate(String idn, Long excludeId, boolean confirmed) {
        if (idn != null && !confirmed && store.existsOtherWithIdNumber(idn, excludeId)) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_X09);
        }
    }

    private static String keepIfMasked(String value, String current, boolean canKeep) {
        return (canKeep && RecordLabels.MASK.equals(value)) ? current : value;
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
