package vn.casevault.user.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.PasswordPolicy;
import vn.casevault.user.domain.User;
import vn.casevault.user.repo.UserRepository;

/**
 * SCRUM-428: moi nguoi dung doi mat khau cua chinh minh (FR-AUTH-11, FR-AUTH-10).
 * Chi nhan userId cua nguoi dang dang nhap, khong nhan ma nguoi dung tu bieu mau nen khong doi duoc
 * mat khau nguoi khac. Mat khau (cu, moi) khong bao gio vao nhat ky (FR-AUDIT-07).
 */
@Service
public class PasswordService {

    private static final String OBJECT = "User";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final AccessAuditLogger audit;

    public PasswordService(UserRepository users, PasswordEncoder encoder, PasswordPolicy policy,
                           AccessAuditLogger audit) {
        this.users = users;
        this.encoder = encoder;
        this.policy = policy;
        this.audit = audit;
    }

    @Transactional
    public void changeOwnPassword(Long userId, String currentPassword, String newPassword, String confirmPassword) {
        User user = users.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));

        // GD-09: co truong xac nhan mat khau; mat khau khong bi trim vi khoang trang co the la mot phan cua mat khau
        if (currentPassword == null || currentPassword.isEmpty()
                || newPassword == null || !newPassword.equals(confirmPassword)
                || !policy.isValid(newPassword)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            audit.record(userId, AuditActions.CHANGE_PASSWORD, OBJECT, userId, AccessAuditLogger.FAILURE);
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }

        user.setPasswordHash(encoder.encode(newPassword));
        users.save(user);
        audit.record(userId, AuditActions.CHANGE_PASSWORD, OBJECT, userId, AccessAuditLogger.SUCCESS);
    }
}
