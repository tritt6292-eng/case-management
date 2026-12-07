package vn.casevault.audit;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * SCRUM-429: Admin xem va loc nhat ky (FR-AUDIT-03, FR-AUDIT-05).
 * Chi doc: khong co phuong thuc sua hoac xoa nao (FR-AUDIT-04, BR-09). Viec xem cung duoc ghi lai,
 * ghi SAU khi truy van de danh sach tra ve khong chua chinh luot xem nay.
 * Co y khong danh dau @Transactional(readOnly): ban ghi SUCCESS tham gia transaction hien tai va can ghi duoc.
 */
@Service
public class AuditLogQueryService {

    private static final Set<String> RESULTS = Set.of(
            AccessAuditLogger.SUCCESS, AccessAuditLogger.FAILURE, AccessAuditLogger.DENIED);

    private final AuditLogStore store;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;

    public AuditLogQueryService(AuditLogStore store, AccessGuard guard, AccessAuditLogger audit) {
        this.store = store;
        this.guard = guard;
        this.audit = audit;
    }

    public PageResult<AuditLogItem> search(AuditLogFilter filter, int page, int size, Actor actor) {
        guard.require(actor, PermissionCodes.AUDIT_VIEW, AuditActions.VIEW_AUDIT_LOG, "AuditLog", null);
        PageResult.requireValid(page, size);

        AuditLogFilter normalized = new AuditLogFilter(filter.userId(), trimToNull(filter.username()),
                filter.from(), filter.to(), trimToNull(filter.action()), trimToNull(filter.result()));
        if (normalized.result() != null && !RESULTS.contains(normalized.result())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        if (normalized.from() != null && normalized.to() != null && normalized.from().isAfter(normalized.to())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }

        PageResult<AuditLogItem> result = store.search(normalized, page, size);
        audit.record(actor.userId(), AuditActions.VIEW_AUDIT_LOG, "AuditLog", null, AccessAuditLogger.SUCCESS);
        return result;
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
