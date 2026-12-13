package vn.casevault.caseflow.service;

import vn.casevault.security.Actor;

import java.util.List;
import java.util.Set;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.Permission;
import vn.casevault.caseflow.domain.StatusTransition;

/** Du lieu mau trung voi du lieu khoi tao V1 (6 trang thai, 4 quyen, 7 dong BR-02). */
final class WorkflowFixtures {

    static final CaseStatus NEW = new CaseStatus(1L, StatusNames.NEW, 1, false);
    static final CaseStatus ASSIGNED = new CaseStatus(2L, StatusNames.ASSIGNED, 2, false);
    static final CaseStatus IN_PROGRESS = new CaseStatus(3L, StatusNames.IN_PROGRESS, 3, false);
    static final CaseStatus PENDING = new CaseStatus(4L, StatusNames.PENDING_REVIEW, 4, false);
    static final CaseStatus APPROVED = new CaseStatus(5L, StatusNames.APPROVED, 5, false);
    static final CaseStatus CLOSED = new CaseStatus(6L, StatusNames.CLOSED, 6, true);
    static final List<CaseStatus> STATUSES = List.of(NEW, ASSIGNED, IN_PROGRESS, PENDING, APPROVED, CLOSED);

    static final Permission P_ASSIGN = new Permission(1L, "CASE_ASSIGN");
    static final Permission P_PROCESS = new Permission(2L, "CASE_PROCESS");
    static final Permission P_REVIEW = new Permission(3L, "CASE_REVIEW");
    static final Permission P_REOPEN = new Permission(4L, "CASE_REOPEN");

    /** 7 chuyen hop le (BR-02). */
    static final List<StatusTransition> TRANSITIONS = List.of(
            new StatusTransition(1L, NEW, ASSIGNED, P_ASSIGN),
            new StatusTransition(2L, ASSIGNED, IN_PROGRESS, P_PROCESS),
            new StatusTransition(3L, IN_PROGRESS, PENDING, P_PROCESS),
            new StatusTransition(4L, PENDING, APPROVED, P_REVIEW),
            new StatusTransition(5L, PENDING, IN_PROGRESS, P_REVIEW),
            new StatusTransition(6L, APPROVED, CLOSED, P_REVIEW),
            new StatusTransition(7L, CLOSED, IN_PROGRESS, P_REOPEN));

    // Vai tro theo ma tran muc 7
    static final Actor MANAGER = new Actor(10L,
            Set.of("CASE_ASSIGN", "CASE_PROCESS", "CASE_REVIEW", "CASE_EDIT"), Set.of());
    static final Actor OFFICER = new Actor(11L, Set.of("CASE_PROCESS", "CASE_EDIT"), Set.of("CASE_PROCESS", "CASE_EDIT"));
    static final Actor ADMIN = new Actor(1L, Set.of("CASE_REOPEN"), Set.of());
    static final Actor VIEWER = new Actor(13L, Set.of(), Set.of());

    private WorkflowFixtures() {
    }
}
