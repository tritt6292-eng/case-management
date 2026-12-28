package vn.casevault.caseflow.service;

/**
 * Mot hanh dong chuyen trang thai ma nguoi dung hien tai duoc phep lam tren ho so (UC-CASE-05).
 * requiresReason: bat buoc nhap ly do (tra ve, mo lai - BR-08). needsAssignee: phai chon nguoi phu trach (phan cong).
 * toStatusId dung cho POST /api/cases/{id}/transitions.
 */
public record TransitionOption(Long toStatusId, String toStatus, boolean requiresReason, boolean needsAssignee) {
}
