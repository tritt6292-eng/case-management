package vn.casevault.audit;

import java.time.Instant;

/** Bo loc nhat ky (FR-AUDIT-03); gia tri null = khong loc. Cac dieu kien ket hop bang AND. */
public record AuditLogFilter(Long userId, String username, Instant from, Instant to,
                             String action, String result) {
}
