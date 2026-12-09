package vn.casevault.security;

import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * FR-AUTH-10: toi thieu [8] ky tu gom chu va so (gia tri cho OTS, cau hinh o
 * casevault.security.password-min-length). Toi da 72 byte UTF-8 vi BCrypt chi dung 72 byte dau:
 * mat khau dai hon se bi cat im lang va hai mat khau khac nhau co the trung nhau.
 */
@Component
public class PasswordPolicy {

    static final int BCRYPT_MAX_BYTES = 72;

    private final int minLength;

    public PasswordPolicy(@Value("${casevault.security.password-min-length:8}") int minLength) {
        this.minLength = minLength;
    }

    public boolean isValid(String password) {
        if (password == null || password.length() < minLength
                || password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            hasLetter |= Character.isLetter(ch);
            hasDigit |= Character.isDigit(ch);
        }
        return hasLetter && hasDigit;
    }
}
