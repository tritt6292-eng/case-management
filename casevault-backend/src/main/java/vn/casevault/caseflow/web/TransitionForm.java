package vn.casevault.caseflow.web;

/** Bieu mau POST /cases/{caseId}/transitions (openapi: TransitionForm). */
public record TransitionForm(Long toStatusId, String reason) {
}
