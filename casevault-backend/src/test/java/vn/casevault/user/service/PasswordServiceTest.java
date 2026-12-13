package vn.casevault.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.PasswordPolicy;
import vn.casevault.user.domain.User;
import vn.casevault.user.repo.UserRepository;

/** SCRUM-428/347: doi mat khau cua chinh minh (FR-AUTH-10, 11). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PasswordServiceTest {

    static final long USER_ID = 5L;

    @Mock UserRepository users;
    @Mock AccessAuditLogger audit;

    final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    PasswordService service;
    User user;
    String oldHash;

    @BeforeEach
    void setUp() {
        oldHash = encoder.encode("Matkhaucu1");
        user = new User(USER_ID, "an.nv", oldHash, "Nguyễn Văn An", null, Instant.parse("2026-11-01T00:00:00Z"));
        lenient().when(users.findById(USER_ID)).thenReturn(Optional.of(user));
        service = new PasswordService(users, encoder, new PasswordPolicy(8), audit);
    }

    private static void assertFails(HttpStatus status, MessageCode code, Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    @Test
    void change_withCorrectCurrentPassword_storesNewHashAndAudits() {
        service.changeOwnPassword(USER_ID, "Matkhaucu1", "Matkhaumoi2", "Matkhaumoi2");

        assertTrue(encoder.matches("Matkhaumoi2", user.getPasswordHash()));
        assertEquals(false, encoder.matches("Matkhaucu1", user.getPasswordHash()));
        assertEquals(false, user.getPasswordHash().contains("Matkhaumoi2"));   // chi luu bam
        verify(users).save(user);
        verify(audit).record(USER_ID, "CHANGE_PASSWORD", "User", USER_ID, AccessAuditLogger.SUCCESS);
    }

    @Test
    void change_withWrongCurrentPassword_returnsMsgE10_auditsFailure_andKeepsHash() {
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.changeOwnPassword(USER_ID, "SaiMatKhau9", "Matkhaumoi2", "Matkhaumoi2"));

        assertEquals(oldHash, user.getPasswordHash());
        verify(users, never()).save(any());
        verify(audit).record(USER_ID, "CHANGE_PASSWORD", "User", USER_ID, AccessAuditLogger.FAILURE);
    }

    @Test
    void change_withWeakOrMismatchedNewPassword_returnsMsgE10() {
        String[][] bad = {
                {"Matkhaucu1", "ngan1", "ngan1"},                       // qua ngan
                {"Matkhaucu1", "chicochuuu", "chicochuuu"},             // thieu so
                {"Matkhaucu1", "Matkhaumoi2", "KhacXacNhan3"},          // xac nhan khong trung (GD-09)
                {"Matkhaucu1", "Matkhaumoi2", null},
                {"Matkhaucu1", null, null},
                {"", "Matkhaumoi2", "Matkhaumoi2"},                     // thieu mat khau hien tai
                {null, "Matkhaumoi2", "Matkhaumoi2"},
        };

        for (String[] c : bad) {
            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                    () -> service.changeOwnPassword(USER_ID, c[0], c[1], c[2]));
        }

        assertEquals(oldHash, user.getPasswordHash());
        verify(users, never()).save(any());
    }

    @Test
    void change_unknownUser_returns404() {
        lenient().when(users.findById(77L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404,
                () -> service.changeOwnPassword(77L, "Matkhaucu1", "Matkhaumoi2", "Matkhaumoi2"));
    }
}
