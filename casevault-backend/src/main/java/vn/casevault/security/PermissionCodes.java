package vn.casevault.security;

/** Ma quyen dung o tang ung dung (khop bang permissions). */
public final class PermissionCodes {

    // ho so vu viec
    public static final String CASE_READ = "CASE_READ";
    public static final String CASE_EDIT = "CASE_EDIT";       // tao va sua ho so
    public static final String CASE_ASSIGN = "CASE_ASSIGN";
    public static final String CASE_PROCESS = "CASE_PROCESS";
    public static final String CASE_REVIEW = "CASE_REVIEW";
    public static final String CASE_REOPEN = "CASE_REOPEN";
    // doi tuong, phuong tien
    public static final String RECORD_READ = "RECORD_READ";
    public static final String RECORD_WRITE = "RECORD_WRITE";
    public static final String SENSITIVE_READ = "SENSITIVE_READ";   // xem day du truong nhay cam
    // tai lieu, ghi chu xu ly (V5). Xem danh sach va xem truoc tai lieu dung CASE_READ.
    public static final String ATTACHMENT_UPLOAD = "ATTACHMENT_UPLOAD";
    public static final String ATTACHMENT_DOWNLOAD = "ATTACHMENT_DOWNLOAD";
    public static final String CASE_NOTE = "CASE_NOTE";           // them ghi chu xu ly
    // quan tri
    public static final String USER_MANAGE = "USER_MANAGE";   // quan ly nguoi dung, gan vai tro
    public static final String ROLE_VIEW = "ROLE_VIEW";       // xem vai tro va quyen
    public static final String ROLE_MANAGE = "ROLE_MANAGE";   // thay doi vai tro va quyen
    public static final String AUDIT_VIEW = "AUDIT_VIEW";     // xem nhat ky truy cap

    private PermissionCodes() {
    }
}
