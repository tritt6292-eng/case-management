package vn.casevault.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** FR-AUTH-10: toi thieu 8 ky tu gom chu va so; toi da 72 byte vi gioi han cua BCrypt. */
class PasswordPolicyTest {

    final PasswordPolicy policy = new PasswordPolicy(8);

    @Test
    void acceptsLettersAndDigitsAtMinimumLength() {
        assertTrue(policy.isValid("abcd1234"));
        assertTrue(policy.isValid("Matkhau2026"));
        assertTrue(policy.isValid("Mậtkhẩu123"));   // chu co dau van la chu
    }

    @Test
    void rejectsTooShort() {
        assertFalse(policy.isValid("abc1234"));   // 7 ky tu
    }

    @Test
    void rejectsMissingLetterOrDigit() {
        assertFalse(policy.isValid("abcdefgh"));
        assertFalse(policy.isValid("12345678"));
        assertFalse(policy.isValid("!!!!????"));
    }

    @Test
    void rejectsNullAndBlank() {
        assertFalse(policy.isValid(null));
        assertFalse(policy.isValid(""));
        assertFalse(policy.isValid("        "));
    }

    @Test
    void rejectsPasswordLongerThanBcryptLimitInBytes() {
        assertTrue(policy.isValid("a1" + "x".repeat(70)));    // dung 72 byte
        assertFalse(policy.isValid("a1" + "x".repeat(71)));   // 73 byte
        assertFalse(policy.isValid("a1" + "đ".repeat(36)));   // 38 ky tu nhung 2*36+2 = 74 byte
    }

    @Test
    void minimumLengthIsConfigurable() {
        assertTrue(new PasswordPolicy(6).isValid("abc123"));
        assertFalse(new PasswordPolicy(10).isValid("abcd1234"));
    }
}
