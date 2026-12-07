package vn.casevault.caseflow.web;

/** Bieu mau POST /cases/{caseId}/assign (openapi: AssignForm; _csrf do Spring Security xu ly). */
public record AssignForm(Long assigneeId) {
}
