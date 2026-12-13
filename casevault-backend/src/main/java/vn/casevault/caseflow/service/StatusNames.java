package vn.casevault.caseflow.service;

/**
 * Ten 6 trang thai (SRS muc 5). Bang chuyen hop le nam o CSDL; cac dieu kien
 * BR-03, BR-04, BR-08 la quy tac o tang ung dung nen tham chieu trang thai theo ten.
 */
public final class StatusNames {

    public static final String NEW = "Mới";
    public static final String ASSIGNED = "Đã phân công";
    public static final String IN_PROGRESS = "Đang xử lý";
    public static final String PENDING_REVIEW = "Chờ duyệt";
    public static final String APPROVED = "Đã duyệt";
    public static final String CLOSED = "Đã đóng";

    private StatusNames() {
    }
}
