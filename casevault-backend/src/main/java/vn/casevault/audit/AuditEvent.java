package vn.casevault.audit;

/**
 * Mot su kien nhat ky (FR-AUDIT-02): thoi diem do logger gan. Co chu y KHONG co truong
 * mat khau, ma phien hay noi dung tep (FR-AUDIT-07).
 */
public record AuditEvent(Long userId, String usernameAttempted, String action,
                         String objectType, Long objectId, String result, String ipAddress) {
}
