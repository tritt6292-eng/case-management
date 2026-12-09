package vn.casevault.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** SCRUM-407/430/347: ghi nhat ky (FR-AUDIT-02, 07; UC-AUDIT-02). */
@ExtendWith(MockitoExtension.class)
class DbAccessAuditLoggerTest {

    static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");

    @Mock AuditLogStore store;
    @Mock PlatformTransactionManager transactionManager;

    DbAccessAuditLogger logger;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        logger = new DbAccessAuditLogger(store, Clock.fixed(NOW, ZoneOffset.UTC), transactionManager);
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void bindRequestFrom(String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddr);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @Test
    void success_joinsCurrentTransaction_andStoresEventWithTimestamp() {
        logger.record(1L, "USER_CREATE", "User", 100L, AccessAuditLogger.SUCCESS);

        verify(store).insert(new AuditEvent(1L, null, "USER_CREATE", "User", 100L, "SUCCESS", null), NOW);
        verify(transactionManager, never()).getTransaction(any());
    }

    @Test
    void denied_isWrittenInItsOwnTransaction_soItSurvivesRollbackOfTheRejectedOperation() {
        logger.record(13L, "VIEW_AUDIT_LOG", "AuditLog", null, AccessAuditLogger.DENIED);

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getValue().getPropagationBehavior());
        verify(store).insert(new AuditEvent(13L, null, "VIEW_AUDIT_LOG", "AuditLog", null, "DENIED", null), NOW);
    }

    @Test
    void failure_isAlsoWrittenInItsOwnTransaction() {
        logger.record(new AuditEvent(null, "ai-do", "LOGIN", null, null, AccessAuditLogger.FAILURE, null));

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getValue().getPropagationBehavior());
    }

    @Test
    void ipAddressComesFromTheCurrentRequest() {
        bindRequestFrom("10.0.0.5");

        logger.record(1L, "USER_LOCK", "User", 5L, AccessAuditLogger.SUCCESS);

        verify(store).insert(new AuditEvent(1L, null, "USER_LOCK", "User", 5L, "SUCCESS", "10.0.0.5"), NOW);
    }

    @Test
    void explicitIpAddressIsKept() {
        bindRequestFrom("10.0.0.5");

        logger.record(new AuditEvent(1L, null, "USER_LOCK", "User", 5L, "SUCCESS", "192.168.1.9"));

        verify(store).insert(new AuditEvent(1L, null, "USER_LOCK", "User", 5L, "SUCCESS", "192.168.1.9"), NOW);
    }

    @Test
    void attackerSuppliedLongUsernameIsTruncatedToColumnSize() {
        String longName = "a".repeat(DbAccessAuditLogger.USERNAME_MAX + 100);

        logger.record(new AuditEvent(null, longName, "LOGIN", null, null, AccessAuditLogger.SUCCESS, null));

        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(store).insert(captor.capture(), any());
        assertEquals(DbAccessAuditLogger.USERNAME_MAX, captor.getValue().usernameAttempted().length());
    }

    @Test
    void eventHasNoFieldForPasswordsSessionIdsOrFileContent() {   // FR-AUDIT-07
        for (var component : AuditEvent.class.getRecordComponents()) {
            String name = component.getName().toLowerCase();
            assertEquals(false, name.contains("password") || name.contains("session") || name.contains("content"), name);
        }
        assertNull(new AuditEvent(null, null, "X", null, null, "SUCCESS", null).ipAddress());
    }

    @Test
    void storeFailureIsNotSwallowed() {
        doThrow(new IllegalStateException("db down")).when(store).insert(any(), any());

        assertThrows(IllegalStateException.class,
                () -> logger.record(1L, "USER_CREATE", "User", 1L, AccessAuditLogger.SUCCESS));
    }
}
