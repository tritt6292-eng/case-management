package vn.casevault.audit;

import java.time.Instant;

/** Mot dong nhat ky (openapi: AuditLogItem). */
public record AuditLogItem(Long id, Instant createdAt, Long userId, String usernameAttempted,
                           String action, String objectType, Long objectId, String result, String ipAddress) {
}
