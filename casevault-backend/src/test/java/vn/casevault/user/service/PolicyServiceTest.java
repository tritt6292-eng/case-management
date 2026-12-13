package vn.casevault.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.testsupport.TestActors.MANAGER;
import static vn.casevault.testsupport.TestActors.VIEWER;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.user.repo.RolePermissionStore;

/** Man hinh "Vai tro va quyen": 7 nhom quyen cua frontend <-> ma quyen trong CSDL. */
class PolicyServiceTest {

    /** Kho gia lap trong bo nho. */
    static class FakeStore implements RolePermissionStore {
        final Map<String, Set<String>> data = new LinkedHashMap<>();
        final Set<String> actorRoles = new LinkedHashSet<>(List.of("Quản lý"));

        @Override public Map<String, Set<String>> permissionCodesByRoleName() { return data; }
        @Override public void grant(String role, String code) { data.get(role).add(code); }
        @Override public void revoke(String role, String code) { data.get(role).remove(code); }
        @Override public Set<String> roleNamesOf(Long userId) { return actorRoles; }
    }

    static final Actor ROLE_ADMIN = new Actor(10L, Set.of("ROLE_VIEW", "ROLE_MANAGE"), Set.of());

    FakeStore store;
    AccessAuditLogger audit;
    PolicyService service;

    @BeforeEach
    void setUp() {
        store = new FakeStore();
        store.data.put("Quản lý", new LinkedHashSet<>(Set.of("CASE_READ", "CASE_EDIT", "CASE_ASSIGN", "CASE_PROCESS",
                "CASE_REVIEW", "CASE_REOPEN", "ROLE_VIEW", "ROLE_MANAGE", "USER_MANAGE", "AUDIT_VIEW")));
        store.data.put("Người xem", new LinkedHashSet<>(Set.of("CASE_READ", "RECORD_READ")));
        audit = org.mockito.Mockito.mock(AccessAuditLogger.class);
        service = new PolicyService(store, new AccessGuard(audit), audit);
    }

    @Test
    void list_resolvesSevenKeysPerRole() {
        List<RolePolicy> list = service.list(ROLE_ADMIN);

        Map<String, Boolean> viewer = list.get(1).permissions();
        assertEquals("Người xem", list.get(1).role());
        assertTrue(viewer.get("casesRead"));
        assertTrue(viewer.get("recordsRead"));
        assertFalse(viewer.get("casesWrite"));
        assertFalse(viewer.get("sensitiveRead"));
        assertEquals(7, viewer.size());
        assertTrue(list.get(0).permissions().get("rolesManage"));
    }

    @Test
    void save_turnsKeyIntoAllItsPermissionCodes() {
        service.save(Map.of("Người xem", Map.of("casesWrite", true, "sensitiveRead", true)), ROLE_ADMIN);

        Set<String> viewer = store.data.get("Người xem");
        assertTrue(viewer.containsAll(Set.of("CASE_EDIT", "CASE_ASSIGN", "CASE_PROCESS", "CASE_REVIEW", "CASE_REOPEN",
                "SENSITIVE_READ")));
        assertTrue(viewer.contains("RECORD_READ"), "nhom khong gui len thi giu nguyen");
    }

    @Test
    void save_withoutRoleManage_isForbidden() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.save(Map.of("Người xem", Map.of("casesWrite", true)), VIEWER));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(audit).record(13L, "ROLE_PERMISSIONS_CHANGE", "Role", null, AccessAuditLogger.DENIED);
    }

    @Test
    void save_withUnknownRoleOrKey_isBadRequest_andChangesNothing() {
        for (Map<String, Map<String, Boolean>> bad : List.of(
                Map.of("Không có", Map.of("casesRead", true)),
                Map.of("Người xem", Map.of("khongCo", true)))) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.save(bad, ROLE_ADMIN));
            assertEquals(MessageCode.MSG_E10, ex.getCode());
        }
        assertEquals(Set.of("CASE_READ", "RECORD_READ"), store.data.get("Người xem"));
        verify(audit, never()).record(any(Long.class), any(), any(), any(), any());
    }

    @Test
    void save_cannotRemoveOwnRolesManage() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.save(Map.of("Quản lý", Map.of("rolesManage", false)), ROLE_ADMIN));
        assertEquals(MessageCode.MSG_E10, ex.getCode());
    }
}
