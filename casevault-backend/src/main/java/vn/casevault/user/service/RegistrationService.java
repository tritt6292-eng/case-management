package vn.casevault.user.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.PasswordPolicy;
import vn.casevault.user.domain.Role;
import vn.casevault.user.domain.User;
import vn.casevault.user.repo.RoleRepository;
import vn.casevault.user.repo.UserRepository;

/**
 * Man hinh "Dang ky" cua frontend: ai cung tu tao duoc tai khoan; tai khoan moi la "Người xem" va dang hoat dong.
 * Email la dinh danh dang nhap (luu them vao cot username de khop khoa duy nhat hien co).
 * Mat khau theo PasswordPolicy (>= 8 ky tu, co chu va so) va phai trung o nhap lai.
 */
@Service
public class RegistrationService {

    public static final String DEFAULT_ROLE = "Người xem";
    static final int NAME_MAX = 80;      // frontend: maxlength 80
    static final int EMAIL_MAX = 255;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final PasswordPolicy passwordPolicy;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public RegistrationService(UserRepository users, RoleRepository roles, PasswordEncoder encoder,
                               PasswordPolicy passwordPolicy, AccessAuditLogger audit, Clock clock) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.passwordPolicy = passwordPolicy;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Long register(String name, String email, String password, String confirm) {
        String fullName = trimToNull(name);
        String mail = trimToNull(email);
        if (fullName == null || fullName.length() > NAME_MAX
                || mail == null || mail.length() > EMAIL_MAX || !EMAIL.matcher(mail).matches()
                || password == null || !password.equals(confirm) || !passwordPolicy.isValid(password)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        mail = mail.toLowerCase();
        if (users.existsByEmailIgnoreCase(mail)) {
            throw duplicate();
        }
        Role role = roles.findByName(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("Thiếu vai trò trong roles: " + DEFAULT_ROLE));

        User user = new User(null, mail, encoder.encode(password), fullName, mail, Instant.now(clock));
        user.setRoles(Set.of(role));
        User saved;
        try {
            saved = users.save(user);
        } catch (DataIntegrityViolationException race) {   // hai nguoi dang ky cung email cung luc
            throw duplicate();
        }
        audit.record(saved.getId(), AuditActions.USER_REGISTER, "User", saved.getId(), AccessAuditLogger.SUCCESS);
        return saved.getId();
    }

    private static BusinessException duplicate() {
        return new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_X10);
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
