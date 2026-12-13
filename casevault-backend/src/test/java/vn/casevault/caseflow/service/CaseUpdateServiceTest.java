package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static vn.casevault.caseflow.service.WorkflowFixtures.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.CaseType;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.CaseTypeRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** SCRUM-398/347: khoa ho so da dong (BR-05) va ghi gia tri cu/moi khi sua (FR-CASE-08). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseUpdateServiceTest {

    static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final long CASE_ID = 1L;

    static final CaseType TYPE_A = new CaseType(1L, "Loại A");
    static final CaseType TYPE_B = new CaseType(2L, "Loại B");

    @Mock CaseFileRepository cases;
    @Mock CaseTypeRepository caseTypes;
    @Mock ProcessingHistoryRepository history;
    @Mock AccessAuditLogger audit;

    CaseUpdateService service;

    @BeforeEach
    void setUp() {
        lenient().when(caseTypes.findById(1L)).thenReturn(Optional.of(TYPE_A));
        lenient().when(caseTypes.findById(2L)).thenReturn(Optional.of(TYPE_B));
        lenient().when(cases.save(any(CaseFile.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new CaseUpdateService(cases, caseTypes, history, new CaseLockGuard(cases), audit, CLOCK);
    }

    // ---------------- helpers ----------------

    private CaseFile caseIn(CaseStatus status, Long assigneeId, Long createdBy) {
        CaseFile c = new CaseFile(CASE_ID, "VV-2026-00001", status, assigneeId, createdBy);
        c.setTitle("Tiêu đề cũ");
        c.setCaseTypeId(1L);
        c.setDescription("Mô tả cũ");
        c.setReceivedDate(LocalDate.of(2026, 11, 20));
        c.setPriority("Thấp");
        lenient().when(cases.findByIdAndDeletedAtIsNull(CASE_ID)).thenReturn(Optional.of(c));
        return c;
    }

    /** Lenh sua giu nguyen moi truong, de cac test chi doi dung truong can thu. */
    private static CaseUpdateCommand same() {
        return new CaseUpdateCommand("Tiêu đề cũ", 1L, "Mô tả cũ", LocalDate.of(2026, 11, 20), "Thấp");
    }

    private static CaseUpdateCommand withTitle(String t) {
        return new CaseUpdateCommand(t, 1L, "Mô tả cũ", LocalDate.of(2026, 11, 20), "Thấp");
    }

    private static void assertFails(HttpStatus status, MessageCode code, Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    private void assertNothingWritten() {
        verify(cases, never()).save(any());
        verify(history, never()).save(any());
    }

    // ---------------- FR-CASE-08: ghi gia tri cu, gia tri moi ----------------

    @Test
    void update_recordsOldAndNewValuesInOneHistoryEntry() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);
        CaseUpdateCommand cmd = new CaseUpdateCommand("Tiêu đề mới", 2L, "Mô tả cũ",
                LocalDate.of(2026, 11, 21), "Cao");

        service.update(CASE_ID, cmd, MANAGER);

        assertEquals("Tiêu đề mới", c.getTitle());
        assertEquals(2L, c.getCaseTypeId());
        assertEquals(LocalDate.of(2026, 11, 21), c.getReceivedDate());
        assertEquals("Cao", c.getPriority());
        assertEquals(NOW, c.getUpdatedAt());
        assertEquals("VV-2026-00001", c.getCaseCode());   // BR-01: ma khong doi

        ArgumentCaptor<ProcessingHistory> captor = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(captor.capture());            // dung mot ban ghi
        ProcessingHistory h = captor.getValue();
        assertEquals(HistoryActions.UPDATE, h.getAction());
        assertEquals(MANAGER.userId(), h.getPerformedBy());
        assertEquals(NOW, h.getPerformedAt());
        assertNull(h.getOldStatusId());
        assertNull(h.getNewStatusId());
        String content = h.getContent();
        assertTrue(content.contains("Tiêu đề: \"Tiêu đề cũ\" → \"Tiêu đề mới\""), content);
        assertTrue(content.contains("Loại vụ việc: \"Loại A\" → \"Loại B\""), content);
        assertTrue(content.contains("Ngày tiếp nhận: \"2026-11-20\" → \"2026-11-21\""), content);
        assertTrue(content.contains("Mức ưu tiên: \"Thấp\" → \"Cao\""), content);
        assertTrue(!content.contains("Mô tả"), "truong khong doi khong duoc ghi: " + content);
        verify(audit).record(10L, "UPDATE_CASE", "CaseFile", CASE_ID, AccessAuditLogger.SUCCESS);
    }

    @Test
    void update_onlyChangedFieldsAppearInHistory() {
        caseIn(NEW, null, 10L);

        service.update(CASE_ID, withTitle("Chỉ đổi tiêu đề"), MANAGER);

        ArgumentCaptor<ProcessingHistory> captor = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(captor.capture());
        assertEquals("Tiêu đề: \"Tiêu đề cũ\" → \"Chỉ đổi tiêu đề\"", captor.getValue().getContent());
    }

    @Test
    void update_withNoRealChange_writesNothing() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);

        service.update(CASE_ID, same(), MANAGER);

        assertNothingWritten();
        assertNull(c.getUpdatedAt());
    }

    @Test
    void update_ignoresSurroundingWhitespaceWhenComparing() {
        caseIn(IN_PROGRESS, 11L, 10L);

        service.update(CASE_ID, withTitle("  Tiêu đề cũ  "), MANAGER);

        assertNothingWritten();
    }

    // ---------------- BR-05: ho so da dong ----------------

    @Test
    void update_closedCase_returnsMsgE12_andChangesNothing() {
        CaseFile c = caseIn(CLOSED, 11L, 10L);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E12,
                () -> service.update(CASE_ID, withTitle("Sửa sau khi đóng"), MANAGER));

        assertEquals("Tiêu đề cũ", c.getTitle());
        assertNothingWritten();
    }

    @Test
    void update_closedCase_byUnauthorizedUser_is403NotE12() {
        caseIn(CLOSED, 11L, 10L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.update(CASE_ID, withTitle("X"), VIEWER));

        assertNothingWritten();
    }

    // ---------------- phan quyen (muc 7) ----------------

    @Test
    void update_byViewer_isForbiddenAndAudited() {
        caseIn(IN_PROGRESS, 11L, 10L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.update(CASE_ID, withTitle("X"), VIEWER));

        verify(audit).record(13L, "UPDATE_CASE", "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
        assertNothingWritten();
    }

    @Test
    void update_byAdmin_isForbidden() {
        caseIn(IN_PROGRESS, 11L, 10L);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.update(CASE_ID, withTitle("X"), ADMIN));   // Admin khong xu ly nghiep vu ho so
    }

    @Test
    void update_officerOnForeignCase_isForbidden() {
        caseIn(IN_PROGRESS, 20L, 10L);   // khong phai 11

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.update(CASE_ID, withTitle("X"), OFFICER));

        assertNothingWritten();
    }

    @Test
    void update_officerOnAssignedOrCreatedCase_isAllowed() {
        CaseFile assigned = caseIn(IN_PROGRESS, OFFICER.userId(), 10L);
        service.update(CASE_ID, withTitle("Được giao"), OFFICER);
        assertEquals("Được giao", assigned.getTitle());

        CaseFile created = caseIn(IN_PROGRESS, 20L, OFFICER.userId());
        service.update(CASE_ID, withTitle("Tự tạo"), OFFICER);
        assertEquals("Tự tạo", created.getTitle());
    }

    // ---------------- du lieu sai: 400 MSG-E10 ----------------

    @Test
    void update_withInvalidData_returnsMsgE10_andChangesNothing() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);
        LocalDate d = LocalDate.of(2026, 11, 20);
        CaseUpdateCommand[] bad = {
                new CaseUpdateCommand(null, 1L, "m", d, "p"),
                new CaseUpdateCommand("   ", 1L, "m", d, "p"),
                new CaseUpdateCommand("x".repeat(CaseUpdateService.TITLE_MAX + 1), 1L, "m", d, "p"),
                new CaseUpdateCommand("t", 1L, "m".repeat(CaseUpdateService.DESCRIPTION_MAX + 1), d, "p"),
                new CaseUpdateCommand("t", 1L, "m", null, "p"),
                new CaseUpdateCommand("t", 1L, "m", d, "y".repeat(CaseUpdateService.PRIORITY_MAX + 1)),
                new CaseUpdateCommand("t", null, "m", d, "p"),
                new CaseUpdateCommand("t", 99L, "m", d, "p"),   // loai vu viec khong ton tai
        };

        for (CaseUpdateCommand cmd : bad) {
            assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, () -> service.update(CASE_ID, cmd, MANAGER));
        }

        assertEquals("Tiêu đề cũ", c.getTitle());
        assertNothingWritten();
    }

    @Test
    void update_blankDescription_isAcceptedAsEmpty() {   // frontend: mo ta khong bat buoc
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);

        service.update(CASE_ID, new CaseUpdateCommand("Tiêu đề cũ", 1L, "  ", LocalDate.of(2026, 11, 20), "Thấp"), MANAGER);

        assertEquals("", c.getDescription());
    }

    @Test
    void update_blankPriority_keepsCurrentPriority() {   // frontend khong co truong uu tien
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);

        service.update(CASE_ID, new CaseUpdateCommand("Tiêu đề mới", 1L, "Mô tả cũ", LocalDate.of(2026, 11, 20), null), MANAGER);

        assertEquals("Thấp", c.getPriority());
        assertEquals("Tiêu đề mới", c.getTitle());
    }

    @Test
    void update_titleAtMaxLength_isAccepted() {
        CaseFile c = caseIn(IN_PROGRESS, 11L, 10L);
        String max = "x".repeat(CaseUpdateService.TITLE_MAX);

        service.update(CASE_ID, withTitle(max), MANAGER);

        assertEquals(max, c.getTitle());
    }

    @Test
    void update_unknownCase_returns404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(77L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.update(77L, same(), MANAGER));
    }
}
