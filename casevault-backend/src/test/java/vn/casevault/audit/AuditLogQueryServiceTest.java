package vn.casevault.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.testsupport.TestActors.ADMIN;
import static vn.casevault.testsupport.TestActors.MANAGER;
import static vn.casevault.testsupport.TestActors.VIEWER;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;

/** SCRUM-429/347: Admin xem va loc nhat ky (FR-AUDIT-03, 05). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditLogQueryServiceTest {

    static final AuditLogFilter NO_FILTER = new AuditLogFilter(null, null, null, null, null, null);

    @Mock AuditLogStore store;
    @Mock AccessAuditLogger audit;

    AuditLogQueryService service;
    PageResult<AuditLogItem> storedPage;

    @BeforeEach
    void setUp() {
        storedPage = new PageResult<>(List.of(new AuditLogItem(10L, Instant.parse("2026-11-23T03:15:00Z"), 2L, null,
                "VIEW_CASE", "CaseFile", 1L, "DENIED", "10.0.0.5")), 0, 20, 1, 1);
        lenient().when(store.search(any(), anyInt(), anyInt())).thenReturn(storedPage);
        service = new AuditLogQueryService(store, new AccessGuard(audit), audit);
    }

    private static void assertFails(HttpStatus status, MessageCode code, Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    @Test
    void admin_getsStoredPage_andTheViewItselfIsLogged() {
        PageResult<AuditLogItem> result = service.search(NO_FILTER, 0, 20, ADMIN);

        assertSame(storedPage, result);
        verify(store).search(NO_FILTER, 0, 20);
        verify(audit).record(1L, "VIEW_AUDIT_LOG", "AuditLog", null, AccessAuditLogger.SUCCESS);   // FR-AUDIT-05
    }

    @Test
    void filtersArePassedThroughWithBlanksNormalizedToNull() {
        Instant from = Instant.parse("2026-11-01T00:00:00Z");
        Instant to = Instant.parse("2026-11-30T23:59:59Z");

        service.search(new AuditLogFilter(2L, "  an.nv ", from, to, " ", "DENIED"), 1, 50, ADMIN);

        ArgumentCaptor<AuditLogFilter> captor = ArgumentCaptor.forClass(AuditLogFilter.class);
        verify(store).search(captor.capture(), org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(50));
        assertEquals(new AuditLogFilter(2L, "an.nv", from, to, null, "DENIED"), captor.getValue());
    }

    @Test
    void nonAdmin_isForbidden_deniedIsLogged_andStoreIsNotQueried() {
        for (var actor : List.of(MANAGER, VIEWER)) {
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.search(NO_FILTER, 0, 20, actor));
        }

        verify(audit).record(10L, "VIEW_AUDIT_LOG", "AuditLog", null, AccessAuditLogger.DENIED);
        verify(audit).record(13L, "VIEW_AUDIT_LOG", "AuditLog", null, AccessAuditLogger.DENIED);
        verify(store, never()).search(any(), anyInt(), anyInt());
    }

    @Test
    void invalidPaging_returnsMsgE10() {
        for (int[] p : new int[][] {{-1, 20}, {0, 0}, {0, 101}}) {
            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.search(NO_FILTER, p[0], p[1], ADMIN));
        }
        verify(store, never()).search(any(), anyInt(), anyInt());
    }

    @Test
    void maximumPageSizeIsAccepted() {
        service.search(NO_FILTER, 0, PageResult.MAX_SIZE, ADMIN);

        verify(store).search(NO_FILTER, 0, PageResult.MAX_SIZE);
    }

    @Test
    void unknownResultValue_returnsMsgE10() {
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.search(new AuditLogFilter(null, null, null, null, null, "MAYBE"), 0, 20, ADMIN));
    }

    @Test
    void timeRangeWithFromAfterTo_returnsMsgE10() {
        Instant from = Instant.parse("2026-11-30T00:00:00Z");
        Instant to = Instant.parse("2026-11-01T00:00:00Z");

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.search(new AuditLogFilter(null, null, from, to, null, null), 0, 20, ADMIN));
    }

    @Test
    void auditLogStoreOffersNoUpdateOrDeleteOperation() {   // FR-AUDIT-04, BR-09
        for (var m : AuditLogStore.class.getMethods()) {
            String name = m.getName().toLowerCase();
            assertEquals(false, name.startsWith("update") || name.startsWith("delete") || name.startsWith("remove"),
                    "AuditLogStore khong duoc co thao tac sua/xoa: " + m.getName());
        }
    }
}
