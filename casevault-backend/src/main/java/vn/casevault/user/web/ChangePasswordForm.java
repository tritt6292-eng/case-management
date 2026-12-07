package vn.casevault.user.web;

/** POST /account/password (openapi: ChangePasswordForm). */
public record ChangePasswordForm(String currentPassword, String newPassword, String confirmPassword) {
}
