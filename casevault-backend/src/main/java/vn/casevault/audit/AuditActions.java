package vn.casevault.audit;

/**
 * Danh muc gia tri cot audit_logs.action do cac module ban giao SCRUM-405..407 va 325/398 su dung.
 * Cac module khac (tai lieu, dang nhap) dung cung bang gia tri nay de loc nhat ky khong bi lech ten.
 */
public final class AuditActions {

    // ho so
    public static final String CHANGE_STATUS = "CHANGE_STATUS";
    public static final String UPDATE_CASE = "UPDATE_CASE";
    public static final String CREATE_CASE = "CREATE_CASE";
    public static final String VIEW_CASES = "VIEW_CASES";
    public static final String REASSIGN_CASE = "REASSIGN_CASE";
    // doi tuong, phuong tien
    public static final String VIEW_SUBJECTS = "VIEW_SUBJECTS";
    public static final String CREATE_SUBJECT = "CREATE_SUBJECT";
    public static final String UPDATE_SUBJECT = "UPDATE_SUBJECT";
    public static final String VIEW_VEHICLES = "VIEW_VEHICLES";
    public static final String CREATE_VEHICLE = "CREATE_VEHICLE";
    public static final String UPDATE_VEHICLE = "UPDATE_VEHICLE";
    public static final String LINK_RECORD = "LINK_RECORD";
    public static final String UNLINK_RECORD = "UNLINK_RECORD";
    // tai lieu: module tai lieu phai ghi su kien nay moi lan tai xuong (UC-ATT-03), ca khi bi tu choi
    public static final String DOWNLOAD_ATTACHMENT = "DOWNLOAD_ATTACHMENT";
    public static final String UPLOAD_ATTACHMENT = "UPLOAD_ATTACHMENT";
    public static final String VIEW_ATTACHMENTS = "VIEW_ATTACHMENTS";   // xem danh sach va xem truoc (UC-ATT-02)
    // ghi chu xu ly
    public static final String ADD_NOTE = "ADD_NOTE";
    // nguoi dung, vai tro, quyen
    public static final String VIEW_USERS = "VIEW_USERS";
    public static final String USER_CREATE = "USER_CREATE";
    public static final String USER_UPDATE = "USER_UPDATE";
    public static final String USER_ROLES_CHANGE = "USER_ROLES_CHANGE";
    public static final String USER_LOCK = "USER_LOCK";
    public static final String USER_UNLOCK = "USER_UNLOCK";
    public static final String VIEW_ROLES = "VIEW_ROLES";
    public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
    public static final String ROLE_PERMISSIONS_CHANGE = "ROLE_PERMISSIONS_CHANGE";
    // dang nhap, dang ky
    public static final String LOGIN = "LOGIN";
    public static final String USER_REGISTER = "USER_REGISTER";
    // nhat ky
    public static final String VIEW_AUDIT_LOG = "VIEW_AUDIT_LOG";
    // bi tu choi o tang bo loc (vi du sai CSRF)
    public static final String ACCESS_DENIED = "ACCESS_DENIED";

    private AuditActions() {
    }
}
