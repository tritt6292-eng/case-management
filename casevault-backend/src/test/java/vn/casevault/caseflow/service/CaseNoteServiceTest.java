package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.util.Set;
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
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;

/** UC-HIST-02 / FR-HIST-02: ghi chu xu ly la mot dong lich su (chi them), khong ghi duoc khi ho so da dong. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseNoteServiceTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-14T03:00:00Z"), ZoneOffset.UTC);
    static final long CASE_ID = 1L;
    static final Actor WRITER = new Actor(10L, Set.of("CASE_NOTE", "CASE_READ"), Set.of());
    static final Actor OWN_ONLY = new Actor(11L, Set.of("CASE_NOTE"), Set.of("CASE_NOTE"));
    static final Actor READER = new Actor(13L, Set.of("CASE_READ"), Set.of());

    @Mock CaseFileRepository cases;
    @Mock ProcessingHistoryRepository history;
    @Mock AccessAuditLogger audit;

    CaseNoteService service;

    @BeforeEach
    void setUp() {
        service = new CaseNoteService(cases, new CaseLockGuard(cases), new AccessGuard(audit), history, audit, CLOCK);
    }

    private void caseIn(CaseStatus status, Long assigneeId, Long createdBy) {
        CaseFile c = new CaseFile(CASE_ID, "VV-2026-00001", status, assigneeId, createdBy);
        lenient().when(cases.findByIdAndDeletedAtIsNull(CASE_ID)).thenReturn(Optional.of(c));
    }

    private static void assertFails(HttpStatus status, MessageCode code, org.junit.jupiter.api.function.Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    @Test
    void addNote_writesOneHistoryRowAndAudit() {
        caseIn(IN_PROGRESS, 20L, 11L);

        service.addNote(CASE_ID, "  Da lien he nguoi dai dien  ", WRITER);

        ArgumentCaptor<ProcessingHistory> captor = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(captor.capture());
        ProcessingHistory h = captor.getValue();
        assertEquals(HistoryActions.ADD_NOTE, h.getAction());
        assertEquals("Da lien he nguoi dai dien", h.getContent());   // da cat khoang trang
        assertEquals(10L, h.getPerformedBy());
        assertEquals(Instant.parse("2026-12-14T03:00:00Z"), h.getPerformedAt());
        assertNull(h.getOldStatusId());
        assertNull(h.getNewStatusId());
        verify(audit).record(10L, AuditActions.ADD_NOTE, "CaseFile", CASE_ID, AccessAuditLogger.SUCCESS);
    }

    @Test
    void addNote_withoutPermission_isDenied() {
        caseIn(IN_PROGRESS, 20L, 11L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.addNote(CASE_ID, "ghi chu", READER));

        verify(audit).record(13L, AuditActions.ADD_NOTE, "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
        verify(history, never()).save(any());
    }

    @Test
    void addNote_onClosedCase_returnsMsgE12() {
        caseIn(CLOSED, 20L, 11L);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E12, () -> service.addNote(CASE_ID, "ghi chu", WRITER));
        verify(history, never()).save(any());
    }

    @Test
    void addNote_blankOrTooLong_returnsMsgE10() {
        caseIn(IN_PROGRESS, 20L, 11L);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.addNote(CASE_ID, "   ", WRITER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.addNote(CASE_ID, null, WRITER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.addNote(CASE_ID, "x".repeat(CaseNoteService.MAX_LENGTH + 1), WRITER));
        verify(history, never()).save(any());
    }

    @Test
    void addNote_ownOnlyPermission_requiresOwnCase() {
        caseIn(IN_PROGRESS, 20L, 30L);   // khong phai ho so cua actor 11

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.addNote(CASE_ID, "ghi chu", OWN_ONLY));
        verify(history, never()).save(any());

        caseIn(IN_PROGRESS, 11L, 30L);   // duoc giao cho actor 11
        service.addNote(CASE_ID, "ghi chu", OWN_ONLY);
        verify(history).save(any(ProcessingHistory.class));
    }

    @Test
    void addNote_unknownCase_returns404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.addNote(99L, "ghi chu", WRITER));
    }
}
