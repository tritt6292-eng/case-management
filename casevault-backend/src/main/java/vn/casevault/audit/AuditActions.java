package vn.casevault.audit;

/**
 * Danh muc gia tri cot audit_logs.action do cac module ban giao SCRUM-405..407 va 325/398 su dung.
 * Cac module khac (tai lieu, dang nhap) dung cung bang gia tri nay de loc nhat ky khong bi lech ten.
 */
public final class AuditActions {

    // ho so
    public static final String CHANGE_STATUS = "CHANGE_STATUS";
    public static final String UPDATE_CASE = "UPDATE_CASE";
    // tai lieu: module tai lieu phai ghi su kien nay moi lan tai xuong (UC-ATT-03), ca khi bi tu choi
    public static final String DOWNLOAD_ATTACHMENT = "DOWNLOAD_ATTACHMENT";
    // nguoi dung, vai tro, quyen
    public static final String VIEW_USERS = "VIEW_USERS";
    public static final String USER_CREATE = "USER_CREATE";
    public static final String USER_UPDATE = "USER_UPDATE";
    public static final String USER_ROLES_CHANGE = "USER_ROLES_CHANGE";
    public static final String USER_LOCK = "USER_LOCK";
    public static final String USER_UNLOCK = "USER_UNLOCK";
    public static final String VIEW_ROLES = "VIEW_ROLES";
    public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
    // nhat ky
    public static final String VIEW_AUDIT_LOG = "VIEW_AUDIT_LOG";
    // bi tu choi o tang bo loc (vi du sai CSRF)
    public static final String ACCESS_DENIED = "ACCESS_DENIED";

    private AuditActions() {
    }
}
