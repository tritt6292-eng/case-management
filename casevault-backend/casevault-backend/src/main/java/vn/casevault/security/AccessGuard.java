package vn.casevault.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** Kiem tra quyen o phia may chu (NFR-SEC-02); tu choi thi ghi nhat ky DENIED roi tra 403 MSG-E04. */
@Component
public class AccessGuard {

    private final AccessAuditLogger audit;

    public AccessGuard(AccessAuditLogger audit) {
        this.audit = audit;
    }

    public void require(Actor actor, String permissionCode, String auditAction, String objectType, Long objectId) {
        if (!actor.has(permissionCode)) {
            audit.record(actor.userId(), auditAction, objectType, objectId, AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
    }
}
