package vn.casevault.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.testsupport.TestActors.ADMIN;
import static vn.casevault.testsupport.TestActors.MANAGER;
import static vn.casevault.testsupport.TestActors.VIEWER;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.PasswordPolicy;
import vn.casevault.user.domain.Role;
import vn.casevault.user.domain.User;
import vn.casevault.user.repo.RoleRepository;
import vn.casevault.user.repo.UserRepository;

/** SCRUM-405/347: tao, sua, khoa, mo khoa tai khoan, gan vai tro (FR-AUTH-06, 07; BR-10, BR-11). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAdminServiceTest {

    static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    static final Role R_ADMIN = new Role(1L, "Admin", null);
    static final Role R_MANAGER = new Role(2L, "Cán bộ quản lý", null);
    static final Role R_OFFICER = new Role(3L, "Cán bộ nghiệp vụ", null);
    static final List<Role> ALL_ROLES = List.of(R_ADMIN, R_MANAGER, R_OFFICER);

    @Mock UserRepository users;
    @Mock RoleRepository roles;
    @Mock AccessAuditLogger audit;

    final PasswordEncoder encoder = new BCryptPasswordEncoder(4);   // cost thap cho test nhanh
    UserAdminService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        lenient().when(roles.findByIdIn(any())).thenAnswer(inv -> {
            Collection<Long> ids = inv.getArgument(0);
            return ALL_ROLES.stream().filter(r -> ids.contains(r.getId())).toList();
        });
        lenient().when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                ReflectionTestUtils.setField(u, "id", 100L);   // gia lap khoa tu tang cua CSDL
            }
            return u;
        });
        service = new UserAdminService(users, roles, encoder, new PasswordPolicy(8),
                new AccessGuard(audit), audit, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    // ---------------- helpers ----------------

    private User existing(Long id, Role... userRoles) {
        User u = new User(id, "an.nv", "hash", "Tên cũ", "cu@example.vn", NOW);
        u.setRoles(Set.of(userRoles));
        lenient().when(users.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    private static UserCreateCommand create(String username, String password, List<Long> roleIds) {
        return new UserCreateCommand(username, "Nguyễn Văn An", "an@example.vn", password, roleIds);
    }

    private static void assertFails(HttpStatus status, MessageCode code, Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    private void assertNothingSaved() {
        verify(users, never()).save(any());
    }

    // ---------------- tao tai khoan (SCRUM-425) ----------------

    @Test
    void create_savesHashedPasswordRolesAndAudits() {
        Long id = service.create(create("  an.nv  ", "Matkhau123", List.of(2L, 3L)), ADMIN);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        User u = captor.getValue();
        assertEquals(100L, id);
        assertEquals("an.nv", u.getUsername());                       // da trim
        assertEquals(User.ACTIVE, u.getStatus());
        assertEquals(NOW, u.getCreatedAt());
        assertNotEquals("Matkhau123", u.getPasswordHash());           // NFR-SEC-01: khong luu ro
        assertTrue(encoder.matches("Matkhau123", u.getPasswordHash()));
        assertEquals(Set.of(R_MANAGER, R_OFFICER), u.getRoles());     // BR-11
        verify(audit).record(1L, "USER_CREATE", "User", 100L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void create_emailIsOptional() {
        service.create(new UserCreateCommand("an.nv", "Nguyễn Văn An", "  ", "Matkhau123", List.of(2L)), ADMIN);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertNull(captor.getValue().getEmail());
    }

    @Test
    void create_duplicateUsername_returnsMsgE11() {
        lenient().when(users.existsByUsername("an.nv")).thenReturn(true);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E11,
                () -> service.create(create("an.nv", "Matkhau123", List.of(2L)), ADMIN));

        assertNothingSaved();
    }

    @Test
    void create_whenConcurrentInsertHitsUniqueConstraint_returnsMsgE11() {
        lenient().when(users.save(any(User.class))).thenThrow(new DataIntegrityViolationException("uk_users_username"));

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E11,
                () -> service.create(create("an.nv", "Matkhau123", List.of(2L)), ADMIN));
    }

    @Test
    void create_withInvalidData_returnsMsgE10() {
        UserCreateCommand[] bad = {
                create(null, "Matkhau123", List.of(2L)),
                create("  ", "Matkhau123", List.of(2L)),
                create("x".repeat(UserAdminService.USERNAME_MAX + 1), "Matkhau123", List.of(2L)),
                new UserCreateCommand("an.nv", null, null, "Matkhau123", List.of(2L)),
                new UserCreateCommand("an.nv", "x".repeat(UserAdminService.FULL_NAME_MAX + 1), null, "Matkhau123", List.of(2L)),
                new UserCreateCommand("an.nv", "An", "khong-phai-email", "Matkhau123", List.of(2L)),
                create("an.nv", "ngan1", List.of(2L)),            // mat khau ngan
                create("an.nv", "chicochu!", List.of(2L)),        // thieu so
                create("an.nv", null, List.of(2L)),
        };

        for (UserCreateCommand cmd : bad) {
            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.create(cmd, ADMIN));
        }
        assertNothingSaved();
    }

    @Test
    void create_withoutRoleOrUnknownRole_returnsMsgE10() {   // BR-11: it nhat mot vai tro
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(create("an.nv", "Matkhau123", null), ADMIN));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(create("an.nv", "Matkhau123", List.of()), ADMIN));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(create("an.nv", "Matkhau123", List.of(2L, 99L)), ADMIN));

        assertNothingSaved();
    }

    // ---------------- sua tai khoan (SCRUM-425) ----------------

    @Test
    void update_changesNameEmailAndRoles_andAuditsBothEvents() {
        User u = existing(5L, R_OFFICER);

        service.update(5L, new UserUpdateCommand("  Tên mới ", "moi@example.vn", List.of(2L)), ADMIN);

        assertEquals("Tên mới", u.getFullName());
        assertEquals("moi@example.vn", u.getEmail());
        assertEquals(Set.of(R_MANAGER), u.getRoles());
        assertEquals("an.nv", u.getUsername());   // GD-10: khong doi ten dang nhap
        assertEquals("hash", u.getPasswordHash());
        verify(audit).record(1L, "USER_UPDATE", "User", 5L, AccessAuditLogger.SUCCESS);
        verify(audit).record(1L, "USER_ROLES_CHANGE", "User", 5L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void update_withSameRoles_doesNotAuditRoleChange() {
        existing(5L, R_OFFICER);

        service.update(5L, new UserUpdateCommand("Tên mới", null, List.of(3L)), ADMIN);

        verify(audit).record(1L, "USER_UPDATE", "User", 5L, AccessAuditLogger.SUCCESS);
        verify(audit, never()).record(1L, "USER_ROLES_CHANGE", "User", 5L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void update_leavingUserWithoutRole_returnsMsgE10() {   // BR-11
        User u = existing(5L, R_OFFICER);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.update(5L, new UserUpdateCommand("Tên", null, List.of()), ADMIN));

        assertEquals(Set.of(R_OFFICER), u.getRoles());
        assertNothingSaved();
    }

    @Test
    void update_invalidNameOrEmail_returnsMsgE10() {
        existing(5L, R_OFFICER);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.update(5L, new UserUpdateCommand(" ", null, List.of(3L)), ADMIN));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.update(5L, new UserUpdateCommand("Tên", "sai-dinh-dang", List.of(3L)), ADMIN));
    }

    @Test
    void update_unknownUser_returns404() {
        lenient().when(users.findById(77L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404,
                () -> service.update(77L, new UserUpdateCommand("Tên", null, List.of(3L)), ADMIN));
    }

    // ---------------- khoa, mo khoa (SCRUM-426) ----------------

    @Test
    void lock_setsLockedStatusAndAudits() {
        User u = existing(5L, R_OFFICER);

        service.lock(5L, ADMIN);

        assertEquals(User.LOCKED, u.getStatus());   // AppUserDetails.isEnabled() se la false (BR-10)
        verify(audit).record(1L, "USER_LOCK", "User", 5L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void lock_ownAccount_isRejected() {
        User self = existing(ADMIN.userId(), R_ADMIN);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.lock(ADMIN.userId(), ADMIN));

        assertEquals(User.ACTIVE, self.getStatus());
        assertNothingSaved();
    }

    @Test
    void lock_unknownUser_returns404() {
        lenient().when(users.findById(77L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.lock(77L, ADMIN));
    }

    @Test
    void unlock_restoresActiveAndResetsLoginCounters() {
        User u = existing(5L, R_OFFICER);
        u.lock();
        u.setFailedLoginCount(5);
        u.setLockedUntil(NOW.plusSeconds(900));

        service.unlock(5L, ADMIN);

        assertEquals(User.ACTIVE, u.getStatus());
        assertEquals(0, u.getFailedLoginCount());
        assertNull(u.getLockedUntil());
        verify(audit).record(1L, "USER_UNLOCK", "User", 5L, AccessAuditLogger.SUCCESS);
    }

    // ---------------- danh sach ----------------

    @Test
    void list_returnsPageWithSortedRoleNamesAndNoPasswordHash() {
        User u = existing(5L, R_OFFICER, R_MANAGER);
        Pageable pageable = PageRequest.of(0, 20);
        lenient().when(users.findAllBy(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(u), pageable, 41));

        PageResult<UserItem> result = service.list(0, 20, ADMIN);

        assertEquals(41, result.totalElements());
        assertEquals(3, result.totalPages());
        UserItem item = result.items().get(0);
        assertEquals("an.nv", item.username());
        assertEquals(List.of("Cán bộ nghiệp vụ", "Cán bộ quản lý"), item.roles());
        assertEquals("ACTIVE", item.status());
    }

    @Test
    void list_invalidPaging_returnsMsgE10() {
        for (int[] p : new int[][] {{-1, 20}, {0, 0}, {0, PageResult.MAX_SIZE + 1}}) {
            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.list(p[0], p[1], ADMIN));
        }
    }

    // ---------------- phan quyen (muc 7): chi Admin ----------------

    @Test
    void everyOperation_byNonAdmin_isForbiddenAndAuditedAsDenied() {
        existing(5L, R_OFFICER);
        UserCreateCommand cmd = create("an.nv", "Matkhau123", List.of(2L));
        UserUpdateCommand upd = new UserUpdateCommand("Tên", null, List.of(2L));

        for (var actor : List.of(MANAGER, VIEWER)) {
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.list(0, 20, actor));
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.create(cmd, actor));
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.update(5L, upd, actor));
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.lock(5L, actor));
            assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.unlock(5L, actor));
        }

        verify(audit).record(10L, "USER_CREATE", "User", null, AccessAuditLogger.DENIED);
        verify(audit).record(13L, "USER_LOCK", "User", 5L, AccessAuditLogger.DENIED);
        assertNothingSaved();
    }
}
