package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.caseflow.service.WorkflowFixtures.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.CaseStatusRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.repo.StatusTransitionRepository;
import vn.casevault.caseflow.repo.UserDirectory;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** SCRUM-347: unit test cac nhanh BR-02 den BR-08 cua CaseWorkflowService. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseWorkflowServiceTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-05T03:00:00Z"), ZoneOffset.UTC);
    static final long CASE_ID = 1L;
    static final long ASSIGNEE_ID = 20L;

    @Mock CaseFileRepository cases;
    @Mock CaseStatusRepository statuses;
    @Mock StatusTransitionRepository transitionRepo;
    @Mock ProcessingHistoryRepository history;
    @Mock UserDirectory users;
    @Mock AccessAuditLogger audit;

    CaseWorkflowService service;

    @BeforeEach
    void setUp() {
        for (CaseStatus s : STATUSES) {
            lenient().when(statuses.findById(s.getId())).thenReturn(Optional.of(s));
            lenient().when(statuses.findByName(s.getName())).thenReturn(Optional.of(s));
        }
        for (StatusTransition t : TRANSITIONS) {
            lenient().when(transitionRepo.findByFromStatus_IdAndToStatus_Id(
                    t.getFromStatus().getId(), t.getToStatus().getId())).thenReturn(Optional.of(t));
        }
        lenient().when(cases.save(any(CaseFile.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(users.existsActive(ASSIGNEE_ID)).thenReturn(true);
        service = new CaseWorkflowService(cases,
                new StatusTransitionService(statuses, transitionRepo), history, users, audit, CLOCK);
    }

    // ---------------- helpers ----------------

    private CaseFile caseIn(CaseStatus status, Long assigneeId, Long createdBy) {
        CaseFile c = new CaseFile(CASE_ID, "VV-2026-00001", status, assigneeId, createdBy);
        lenient().when(cases.findByIdAndDeletedAtIsNull(CASE_ID)).thenReturn(Optional.of(c));
        return c;
    }

    private static void assertFails(HttpStatus status, MessageCode code, org.junit.jupiter.api.function.Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    private ProcessingHistory savedHistory() {
        ArgumentCaptor<ProcessingHistory> captor = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(captor.capture());   // BR-07: dung mot ban ghi
        return captor.getValue();
    }

    private void assertNoChange() {
        verify(history, never()).save(any());
        verify(cases, never()).save(any());
    }

    // ---------------- phan cong (Moi -> Da phan cong) ----------------

    @Test
    void assign_fromNew_setsAssigneeStatusAndWritesHistory() {
        CaseFile c = caseIn(NEW, null, 11L);

        service.assign(CASE_ID, ASSIGNEE_ID, MANAGER);

        assertSame(ASSIGNED, c.getStatus());
        assertEquals(ASSIGNEE_ID, c.getAssigneeId());
        assertEquals(Instant.parse("2026-12-05T03:00:00Z"), c.getUpdatedAt());
        ProcessingHistory h = savedHistory();
        assertEquals(HistoryActions.ASSIGN, h.getAction());
        assertEquals(10L, h.getPerformedBy());
        assertEquals(1L, h.getOldStatusId());
        assertEquals(2L, h.getNewStatusId());
        verify(audit).record(10L, "CHANGE_STATUS", "CaseFile", CASE_ID, AccessAuditLogger.SUCCESS);
    }

    @Test
    void assign_whenNotNew_returnsMsgE05() {
        CaseFile c = caseIn(IN_PROGRESS, ASSIGNEE_ID, 11L);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E05, () -> service.assign(CASE_ID, 21L, MANAGER));

        assertSame(IN_PROGRESS, c.getStatus());
        assertNoChange();
    }

    @Test
    void assign_withoutAssignee_returnsMsgE07() {
        caseIn(NEW, null, 11L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E07, () -> service.assign(CASE_ID, null, MANAGER));

        assertNoChange();
    }

    @Test
    void assign_withUnknownOrLockedAssignee_returnsMsgE10() {
        caseIn(NEW, null, 11L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.assign(CASE_ID, 999L, MANAGER));

        assertNoChange();
    }

    @Test
    void assign_byOfficer_isForbiddenAndAudited() {
        caseIn(NEW, null, 11L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.assign(CASE_ID, ASSIGNEE_ID, OFFICER));

        verify(audit).record(11L, "CHANGE_STATUS", "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
        assertNoChange();
    }

    @Test
    void unknownCase_returns404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(77L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.assign(77L, ASSIGNEE_ID, MANAGER));
    }

    // ---------------- 7 chuyen hop le (BR-02) qua changeStatus ----------------

    @Test
    void start_assignedToInProgress_byAssignedOfficer() {
        CaseFile c = caseIn(ASSIGNED, 11L, 10L);

        service.changeStatus(CASE_ID, IN_PROGRESS.getId(), null, OFFICER);

        assertSame(IN_PROGRESS, c.getStatus());
        ProcessingHistory h = savedHistory();
        assertEquals(HistoryActions.STATUS_CHANGE, h.getAction());
        assertEquals(2L, h.getOldStatusId());
        assertEquals(3L, h.getNewStatusId());
    }

    @Test
    void submit_inProgressToPending_whenHasNote() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);
        lenient().when(history.countByCaseFileIdAndAction(CASE_ID, HistoryActions.ADD_NOTE)).thenReturn(1L);

        service.changeStatus(CASE_ID, PENDING.getId(), null, OFFICER);

        assertSame(PENDING, c.getStatus());
        assertEquals(4L, savedHistory().getNewStatusId());
    }

    @Test
    void approve_pendingToApproved_byAnotherManager() {
        CaseFile c = caseIn(PENDING, 11L, 10L);   // nguoi phu trach 11, nguoi duyet 10

        service.changeStatus(CASE_ID, APPROVED.getId(), null, MANAGER);

        assertSame(APPROVED, c.getStatus());
        assertEquals(5L, savedHistory().getNewStatusId());
    }

    @Test
    void return_pendingToInProgress_withReason_storesReasonInHistory() {
        CaseFile c = caseIn(PENDING, 11L, 10L);

        service.changeStatus(CASE_ID, IN_PROGRESS.getId(), "  Thiếu biên bản hiện trường ", MANAGER);

        assertSame(IN_PROGRESS, c.getStatus());
        ProcessingHistory h = savedHistory();
        assertEquals("Thiếu biên bản hiện trường", h.getContent());
        assertEquals(4L, h.getOldStatusId());
        assertEquals(3L, h.getNewStatusId());
    }

    @Test
    void close_approvedToClosed_byManager() {
        CaseFile c = caseIn(APPROVED, 11L, 10L);

        service.changeStatus(CASE_ID, CLOSED.getId(), null, MANAGER);

        assertSame(CLOSED, c.getStatus());
        assertEquals(6L, savedHistory().getNewStatusId());
    }

    @Test
    void reopen_closedToInProgress_byAdminWithReason() {
        CaseFile c = caseIn(CLOSED, 11L, 10L);

        service.changeStatus(CASE_ID, IN_PROGRESS.getId(), "Bổ sung chứng cứ mới", ADMIN);

        assertSame(IN_PROGRESS, c.getStatus());
        assertEquals("Bổ sung chứng cứ mới", savedHistory().getContent());
    }

    // ---------------- BR-02: chuyen sai ----------------

    @Test
    void invalidTransition_newToApproved_returnsMsgE05() {
        caseIn(NEW, null, 10L);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E05,
                () -> service.changeStatus(CASE_ID, APPROVED.getId(), null, MANAGER));

        assertNoChange();
    }

    @Test
    void assignedTargetThroughTransitionsEndpoint_returnsMsgE05() {
        caseIn(NEW, null, 10L);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E05,
                () -> service.changeStatus(CASE_ID, ASSIGNED.getId(), null, MANAGER));

        assertNoChange();
    }

    @Test
    void unknownOrMissingTargetStatus_returnsMsgE10() {
        caseIn(NEW, null, 10L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.changeStatus(CASE_ID, 99L, null, MANAGER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.changeStatus(CASE_ID, null, null, MANAGER));
    }

    // ---------------- BR-03: phai co nguoi phu trach ----------------

    @Test
    void start_withoutAssignee_returnsMsgE07() {
        caseIn(ASSIGNED, null, 10L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E07,
                () -> service.changeStatus(CASE_ID, IN_PROGRESS.getId(), null, MANAGER));

        assertNoChange();
    }

    // ---------------- BR-04: nguoi duyet khac nguoi xu ly ----------------

    @Test
    void approve_byTheAssignee_isForbiddenWithMsgE04() {
        CaseFile c = caseIn(PENDING, MANAGER.userId(), 11L);   // quan ly nay cung la nguoi phu trach

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.changeStatus(CASE_ID, APPROVED.getId(), null, MANAGER));

        assertSame(PENDING, c.getStatus());
        verify(audit).record(10L, "CHANGE_STATUS", "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
        assertNoChange();
    }

    // ---------------- BR-08: tra ve / mo lai bat buoc ly do ----------------

    @Test
    void return_withoutReason_returnsMsgE06() {
        for (String blank : new String[] {null, "", "   "}) {
            CaseFile c = caseIn(PENDING, 11L, 10L);

            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E06,
                    () -> service.changeStatus(CASE_ID, IN_PROGRESS.getId(), blank, MANAGER));

            assertSame(PENDING, c.getStatus());
        }
        assertNoChange();
    }

    @Test
    void reopen_withoutReason_returnsMsgE10() {
        caseIn(CLOSED, 11L, 10L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.changeStatus(CASE_ID, IN_PROGRESS.getId(), " ", ADMIN));

        assertNoChange();
    }

    // ---------------- gui duyet can ghi chu xu ly (BR-02, gia dinh GD-08) ----------------

    @Test
    void submit_withoutNote_returnsMsgX01() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);   // history.count... mac dinh 0

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_X01,
                () -> service.changeStatus(CASE_ID, PENDING.getId(), null, OFFICER));

        assertSame(IN_PROGRESS, c.getStatus());
        assertNoChange();
    }

    // ---------------- phan quyen (muc 7) ----------------

    @Test
    void officer_onCaseNotCreatedNorAssigned_isForbidden() {
        CaseFile c = caseIn(ASSIGNED, 20L, 10L);   // khong phai 11

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.changeStatus(CASE_ID, IN_PROGRESS.getId(), null, OFFICER));

        assertSame(ASSIGNED, c.getStatus());
        verify(audit).record(11L, "CHANGE_STATUS", "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
    }

    @Test
    void officer_onCaseTheyCreated_isAllowed() {
        CaseFile c = caseIn(ASSIGNED, 20L, OFFICER.userId());   // do 11 tao

        service.changeStatus(CASE_ID, IN_PROGRESS.getId(), null, OFFICER);

        assertSame(IN_PROGRESS, c.getStatus());
    }

    @Test
    void viewer_cannotChangeStatus() {
        caseIn(PENDING, 11L, 10L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.changeStatus(CASE_ID, APPROVED.getId(), null, VIEWER));

        assertNoChange();
    }

    @Test
    void manager_cannotReopen_onlyAdminCan() {
        caseIn(CLOSED, 11L, 10L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.changeStatus(CASE_ID, IN_PROGRESS.getId(), "Lý do", MANAGER));

        assertNoChange();
    }

    @Test
    void failedTransition_leavesAssigneeUntouched() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);

        assertThrows(BusinessException.class,
                () -> service.changeStatus(CASE_ID, APPROVED.getId(), null, MANAGER));   // khong hop le

        assertEquals(11L, c.getAssigneeId());
        assertNull(c.getUpdatedAt());
    }
}
