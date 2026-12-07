package vn.casevault.security;

/** Ma quyen dung o tang ung dung (khop bang permissions). */
public final class PermissionCodes {

    public static final String CASE_EDIT = "CASE_EDIT";
    public static final String USER_MANAGE = "USER_MANAGE";   // quan ly nguoi dung, gan vai tro
    public static final String ROLE_VIEW = "ROLE_VIEW";       // xem vai tro va quyen
    public static final String AUDIT_VIEW = "AUDIT_VIEW";     // xem nhat ky truy cap

    private PermissionCodes() {
    }
}
