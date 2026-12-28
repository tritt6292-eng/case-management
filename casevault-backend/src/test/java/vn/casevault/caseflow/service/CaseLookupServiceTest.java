package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static vn.casevault.caseflow.service.WorkflowFixtures.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.AssigneeDirectory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.StatusTransitionRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;

/** Nut hanh dong hop le tren ho so: bang BR-02 loc theo quyen, quyen own_only va BR-04. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseLookupServiceTest {

    static final long CASE_ID = 1L;
    // Quan ly: moi quyen xu ly + doc; Nguoi xem: chi doc
    static final Actor FULL = new Actor(10L,
            Set.of("CASE_READ", "CASE_EDIT", "CASE_ASSIGN", "CASE_PROCESS", "CASE_REVIEW", "CASE_REOPEN"), Set.of());
    static final Actor READ_ONLY = new Actor(13L, Set.of("CASE_READ"), Set.of());
    static final Actor OWN_ONLY = new Actor(11L, Set.of("CASE_READ", "CASE_PROCESS"), Set.of("CASE_PROCESS"));

    @Mock CaseFileRepository cases;
    @Mock StatusTransitionRepository transitionRepo;
    @Mock AssigneeDirectory assignees;
    @Mock AccessAuditLogger audit;

    CaseLookupService service;

    @BeforeEach
    void setUp() {
        for (CaseStatus s : STATUSES) {
            List<StatusTransition> from = TRANSITIONS.stream().filter(t -> t.getFromStatus().getId().equals(s.getId())).toList();
            lenient().when(transitionRepo.findByFromStatus_Id(s.getId())).thenReturn(from);
        }
        service = new CaseLookupService(cases, transitionRepo, assignees, new AccessGuard(audit));
    }

    private void caseIn(CaseStatus status, Long assigneeId, Long createdBy) {
        CaseFile c = new CaseFile(CASE_ID, "VV-2026-00001", status, assigneeId, createdBy);
        lenient().when(cases.findByIdAndDeletedAtIsNull(CASE_ID)).thenReturn(Optional.of(c));
    }

    private static List<String> names(List<TransitionOption> options) {
        return options.stream().map(TransitionOption::toStatus).toList();
    }

    @Test
    void newCase_offersAssignmentWithAssigneeRequired() {
        caseIn(NEW, null, 11L);

        List<TransitionOption> options = service.transitionOptions(CASE_ID, FULL);

        assertEquals(List.of(StatusNames.ASSIGNED), names(options));
        assertTrue(options.get(0).needsAssignee());
        assertFalse(options.get(0).requiresReason());
        assertEquals(ASSIGNED.getId(), options.get(0).toStatusId());
    }

    @Test
    void pendingReview_offersApproveAndReturnWithReason() {
        caseIn(PENDING, 20L, 11L);

        List<TransitionOption> options = service.transitionOptions(CASE_ID, FULL);

        assertEquals(List.of(StatusNames.IN_PROGRESS, StatusNames.APPROVED), names(options));   // theo thu tu trang thai
        assertTrue(options.get(0).requiresReason());    // tra ve: bat buoc ly do (BR-08)
        assertFalse(options.get(1).requiresReason());
    }

    @Test
    void approver_cannotApproveOwnCase_br04() {
        caseIn(PENDING, 10L, 11L);   // nguoi duyet cung la nguoi phu trach

        assertEquals(List.of(StatusNames.IN_PROGRESS), names(service.transitionOptions(CASE_ID, FULL)));
    }

    @Test
    void closedCase_reopenRequiresReason() {
        caseIn(CLOSED, 20L, 11L);

        List<TransitionOption> options = service.transitionOptions(CASE_ID, FULL);

        assertEquals(List.of(StatusNames.IN_PROGRESS), names(options));
        assertTrue(options.get(0).requiresReason());
    }

    @Test
    void readOnlyUser_getsNoActions() {
        caseIn(IN_PROGRESS, 20L, 11L);

        assertTrue(service.transitionOptions(CASE_ID, READ_ONLY).isEmpty());
    }

    @Test
    void ownOnlyPermission_onlyOnOwnCases() {
        caseIn(ASSIGNED, 20L, 30L);   // ho so cua nguoi khac
        assertTrue(service.transitionOptions(CASE_ID, OWN_ONLY).isEmpty());

        caseIn(ASSIGNED, 11L, 30L);   // duoc giao cho actor 11
        assertEquals(List.of(StatusNames.IN_PROGRESS), names(service.transitionOptions(CASE_ID, OWN_ONLY)));
    }

    @Test
    void unknownCase_returns404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.transitionOptions(99L, FULL));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void assigneeOptions_requireEditPermission() {
        lenient().when(assignees.listActive()).thenReturn(List.of(new AssigneeOption(1L, "Nguyễn Văn An")));

        assertEquals(1, service.assigneeOptions(FULL).size());
        BusinessException ex = assertThrows(BusinessException.class, () -> service.assigneeOptions(READ_ONLY));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
