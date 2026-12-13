package vn.casevault.audit;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Ghi nhat ky vao audit_logs (SCRUM-407/430).
 *
 * - SUCCESS: tham gia transaction cua thao tac, nen thao tac that bai thi khong con dong "thanh cong".
 * - DENIED, FAILURE: ghi trong transaction RIENG; neu khong, viec nem loi tu choi se rollback luon dong nhat ky.
 * - Loi ghi nhat ky KHONG bi nuot: ngoai le lan len va thao tac that bai (UC-AUDIT-02, quyet dinh cua nhom con cho).
 * - IP lay tu getRemoteAddr(); sau reverse proxy can bat server.forward-headers-strategy de co IP that.
 */
@Component
public class DbAccessAuditLogger implements AccessAuditLogger {

    static final int USERNAME_MAX = 255;   // audit_logs.username_attempted VARCHAR(255) (V4: dang nhap bang email)
    static final int ACTION_MAX = 50;
    static final int OBJECT_TYPE_MAX = 50;
    static final int IP_MAX = 45;

    private final AuditLogStore store;
    private final Clock clock;
    private final TransactionTemplate requiresNew;

    public DbAccessAuditLogger(AuditLogStore store, Clock clock, PlatformTransactionManager transactionManager) {
        this.store = store;
        this.clock = clock;
        this.requiresNew = new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void record(AuditEvent event) {
        final AuditEvent prepared = new AuditEvent(
                event.userId(),
                truncate(event.usernameAttempted(), USERNAME_MAX),   // ten dang nhap do nguoi la nhap co the rat dai
                truncate(event.action(), ACTION_MAX),
                truncate(event.objectType(), OBJECT_TYPE_MAX),
                event.objectId(),
                event.result(),
                event.ipAddress() != null ? truncate(event.ipAddress(), IP_MAX) : currentIp());
        final Instant now = Instant.now(clock);

        if (DENIED.equals(prepared.result()) || FAILURE.equals(prepared.result())) {
            requiresNew.executeWithoutResult(status -> store.insert(prepared, now));
        } else {
            store.insert(prepared, now);
        }
    }

    private static String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return truncate(attrs.getRequest().getRemoteAddr(), IP_MAX);
        }
        return null;
    }

    private static String truncate(String value, int max) {
        return (value != null && value.length() > max) ? value.substring(0, max) : value;
    }
}
