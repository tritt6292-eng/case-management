package vn.casevault.audit;

import java.time.Instant;
import vn.casevault.common.PageResult;

/** Kho nhat ky: chi them va doc. Khong co thao tac sua hoac xoa (FR-AUDIT-04, BR-09). */
public interface AuditLogStore {

    void insert(AuditEvent event, Instant createdAt);

    PageResult<AuditLogItem> search(AuditLogFilter filter, int page, int size);
}
