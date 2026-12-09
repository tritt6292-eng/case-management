package vn.casevault.user.service;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PasswordPolicy;
import vn.casevault.security.PermissionCodes;
import vn.casevault.user.domain.Role;
import vn.casevault.user.domain.User;
import vn.casevault.user.repo.RoleRepository;
import vn.casevault.user.repo.UserRepository;

/**
 * SCRUM-405 (425, 426): quan ly nguoi dung cho Admin (FR-AUTH-06, 07; BR-10, BR-11).
 *
 * Thu tu kiem tra: quyen (403) -> ton tai (404) -> du lieu (400 MSG-E10) -> trung ten dang nhap (409 MSG-E11).
 * Khong co thao tac xoa tai khoan: chi khoa (BR-10). Admin khong tu khoa chinh minh (UC-AUTH-03).
 */
@Service
public class UserAdminService {

    static final int USERNAME_MAX = 50;    // users.username VARCHAR(50)
    static final int FULL_NAME_MAX = 100;  // users.full_name VARCHAR(100)
    static final int EMAIL_MAX = 255;      // users.email VARCHAR(255)
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String OBJECT = "User";

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final PasswordPolicy passwordPolicy;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public UserAdminService(UserRepository users, RoleRepository roles, PasswordEncoder encoder,
                            PasswordPolicy passwordPolicy, AccessGuard guard, AccessAuditLogger audit, Clock clock) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.passwordPolicy = passwordPolicy;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<UserItem> list(int page, int size, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.VIEW_USERS, OBJECT, null);
        PageResult.requireValid(page, size);
        Page<User> result = users.findAllBy(PageRequest.of(page, size, Sort.by("id")));
        return new PageResult<>(result.getContent().stream().map(UserItem::from).toList(),
                page, size, result.getTotalElements(), result.getTotalPages());
    }

    /** SCRUM-425: tao tai khoan, mat khau luu bam, kiem tra trung ten dang nhap. Tra ve ma nguoi dung moi. */
    @Transactional
    public Long create(UserCreateCommand cmd, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.USER_CREATE, OBJECT, null);

        String username = trimToNull(cmd.username());
        String fullName = trimToNull(cmd.fullName());
        String email = trimToNull(cmd.email());
        if (username == null || username.length() > USERNAME_MAX
                || !validFullName(fullName) || !validEmail(email)
                || !passwordPolicy.isValid(cmd.password())) {
            throw badRequest();
        }
        Set<Role> roleSet = resolveRoles(cmd.roleIds());

        if (users.existsByUsername(username)) {
            throw duplicateUsername();
        }
        User user = new User(null, username, encoder.encode(cmd.password()), fullName, email, Instant.now(clock));
        user.setRoles(roleSet);
        User saved;
        try {
            saved = users.save(user);
        } catch (DataIntegrityViolationException race) {   // hai Admin tao cung ten cung luc
            throw duplicateUsername();
        }
        audit.record(actor.userId(), AuditActions.USER_CREATE, OBJECT, saved.getId(), AccessAuditLogger.SUCCESS);
        return saved.getId();
    }

    /** SCRUM-425: sua ho ten, email, vai tro. Khong doi ten dang nhap, khong doi mat khau. */
    @Transactional
    public void update(Long userId, UserUpdateCommand cmd, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.USER_UPDATE, OBJECT, userId);
        User user = load(userId);

        String fullName = trimToNull(cmd.fullName());
        String email = trimToNull(cmd.email());
        if (!validFullName(fullName) || !validEmail(email)) {
            throw badRequest();
        }
        Set<Role> newRoles = resolveRoles(cmd.roleIds());

        Set<Long> oldIds = user.getRoles().stream().map(Role::getId).collect(Collectors.toSet());
        Set<Long> newIds = newRoles.stream().map(Role::getId).collect(Collectors.toSet());
        boolean rolesChanged = !oldIds.equals(newIds);

        user.setFullName(fullName);
        user.setEmail(email);
        if (rolesChanged) {
            user.setRoles(newRoles);
        }
        users.save(user);

        audit.record(actor.userId(), AuditActions.USER_UPDATE, OBJECT, userId, AccessAuditLogger.SUCCESS);
        if (rolesChanged) {   // FR-AUDIT-01: thay doi vai tro la su kien rieng
            audit.record(actor.userId(), AuditActions.USER_ROLES_CHANGE, OBJECT, userId, AccessAuditLogger.SUCCESS);
        }
    }

    /** SCRUM-426: khoa tai khoan; tai khoan khoa khong dang nhap duoc (BR-10, AppUserDetails.isEnabled). */
    @Transactional
    public void lock(Long userId, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.USER_LOCK, OBJECT, userId);
        if (userId != null && userId.equals(actor.userId())) {   // UC-AUTH-03: khong tu khoa minh
            throw badRequest();
        }
        User user = load(userId);
        user.lock();
        users.save(user);
        audit.record(actor.userId(), AuditActions.USER_LOCK, OBJECT, userId, AccessAuditLogger.SUCCESS);
    }

    /** SCRUM-426: mo khoa, dat lai bo dem dang nhap sai. */
    @Transactional
    public void unlock(Long userId, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.USER_UNLOCK, OBJECT, userId);
        User user = load(userId);
        user.unlock();
        users.save(user);
        audit.record(actor.userId(), AuditActions.USER_UNLOCK, OBJECT, userId, AccessAuditLogger.SUCCESS);
    }

    /**
     * Man hinh "Nguoi dung" cua frontend: moi tai khoan dung dung mot vai tro, chon trong danh sach.
     * Thay thanh phan vai tro bang vai tro moi; khong tu doi vai tro cua chinh minh (frontend khoa o chon do).
     */
    @Transactional
    public void changeRole(Long userId, String roleName, Actor actor) {
        guard.require(actor, PermissionCodes.USER_MANAGE, AuditActions.USER_ROLES_CHANGE, OBJECT, userId);
        if (userId != null && userId.equals(actor.userId())) {
            throw badRequest();
        }
        User user = load(userId);
        String name = trimToNull(roleName);
        if (name == null) {
            throw badRequest();
        }
        Role role = roles.findByName(name).orElseThrow(UserAdminService::badRequest);

        boolean unchanged = user.getRoles().size() == 1 && user.getRoles().iterator().next().getId().equals(role.getId());
        if (unchanged) {
            return;
        }
        user.setRoles(Set.of(role));
        users.save(user);
        audit.record(actor.userId(), AuditActions.USER_ROLES_CHANGE, OBJECT, userId, AccessAuditLogger.SUCCESS);
    }

    // ------------------------------------------------------------------

    private User load(Long userId) {
        if (userId == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
        }
        return users.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
    }

    /** BR-11: it nhat mot vai tro; ma vai tro khong ton tai thi tu choi ca lan. */
    private Set<Role> resolveRoles(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty() || roleIds.contains(null)) {
            throw badRequest();
        }
        Set<Long> wanted = new HashSet<>(roleIds);
        Set<Role> found = new HashSet<>(roles.findByIdIn(wanted));
        if (found.size() != wanted.size()) {
            throw badRequest();
        }
        return found;
    }

    private static boolean validFullName(String fullName) {
        return fullName != null && fullName.length() <= FULL_NAME_MAX;
    }

    /** Email khong bat buoc (users.email NULL); neu co thi phai dung dinh dang. */
    private static boolean validEmail(String email) {
        return email == null || (email.length() <= EMAIL_MAX && EMAIL.matcher(email).matches());
    }

    private static BusinessException badRequest() {
        return new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
    }

    private static BusinessException duplicateUsername() {
        return new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E11);
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
