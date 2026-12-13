package vn.casevault.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.testsupport.TestActors.ADMIN;
import static vn.casevault.testsupport.TestActors.MANAGER;
import static vn.casevault.testsupport.TestActors.VIEWER;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.user.repo.RoleQueryRepository;

/** SCRUM-427/347: Admin xem vai tro va quyen (FR-AUTH-08). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleQueryServiceTest {

    @Mock RoleQueryRepository repository;
    @Mock AccessAuditLogger audit;

    RoleQueryService service;

    @BeforeEach
    void setUp() {
        service = new RoleQueryService(repository, new AccessGuard(audit));
    }

    @Test
    void admin_seesRolesWithTheirPermissionsIncludingOwnOnlyFlag() {
        List<RoleItem> roles = List.of(
                new RoleItem(3L, "Cán bộ nghiệp vụ", null,
                        List.of(new PermissionItem(2L, "CASE_PROCESS", "Bắt đầu xử lý, gửi duyệt", true))));
        lenient().when(repository.findAllWithPermissions()).thenReturn(roles);

        List<RoleItem> result = service.listRolesWithPermissions(ADMIN);

        assertSame(roles, result);
        assertEquals(true, result.get(0).permissions().get(0).ownOnly());   // ky hieu ◐
    }

    @Test
    void nonAdmin_isForbidden_auditedAsDenied_andNothingIsRead() {
        for (var actor : List.of(MANAGER, VIEWER)) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.listRolesWithPermissions(actor));
            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            assertEquals(MessageCode.MSG_E04, ex.getCode());
        }

        verify(audit).record(10L, "VIEW_ROLES", "Role", null, AccessAuditLogger.DENIED);
        verify(audit).record(13L, "VIEW_ROLES", "Role", null, AccessAuditLogger.DENIED);
        verify(repository, never()).findAllWithPermissions();
    }
}
