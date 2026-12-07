package vn.casevault.audit;

/**
 * Diem ghi nhat ky truy cap DUY NHAT (UC-AUDIT-02): khong de tung chuc nang tu ghi vao bang.
 * Ban ghi DENIED va FAILURE duoc ghi trong transaction rieng de khong bi rollback cung thao tac
 * bi tu choi (xem DbAccessAuditLogger).
 */
public interface AccessAuditLogger {

    String SUCCESS = "SUCCESS";
    String FAILURE = "FAILURE";
    String DENIED = "DENIED";   // GD-12 trong openapi.yaml

    void record(AuditEvent event);

    /** Dang ngan cho cac thao tac cua nguoi dung da dang nhap; dia chi IP lay tu yeu cau hien tai. */
    default void record(Long userId, String action, String objectType, Long objectId, String result) {
        record(new AuditEvent(userId, null, action, objectType, objectId, result, null));
    }
}
