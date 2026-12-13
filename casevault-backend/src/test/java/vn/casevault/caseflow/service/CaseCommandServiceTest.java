package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import vn.casevault.caseflow.repo.CaseStatusRepository;
import vn.casevault.caseflow.repo.CaseTypeRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.repo.UserDirectory;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** Form tao/sua ho so cua frontend duoc anh xa vao quy trinh co san (BR-02..BR-08). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CaseCommandServiceTest {

    static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    @Mock CaseFileRepository cases;
    @Mock CaseTypeRepository caseTypes;
    @Mock CaseStatusRepository statuses;
    @Mock ProcessingHistoryRepository history;
    @Mock UserDirectory users;
    @Mock CaseUpdateService updates;
    @Mock CaseWorkflowService workflow;
    @Mock CaseLockGuard lockGuard;
    @Mock CaseCodeGenerator codes;
    @Mock AccessAuditLogger audit;

    CaseCommandService service;

    @BeforeEach
    void setUp() {
        lenient().when(statuses.findByName(StatusNames.NEW)).thenReturn(Optional.of(NEW));
        lenient().when(statuses.findByName(StatusNames.ASSIGNED)).thenReturn(Optional.of(ASSIGNED));
        lenient().when(statuses.findByName(StatusNames.APPROVED)).thenReturn(Optional.of(APPROVED));
        lenient().when(statuses.findByName(StatusNames.IN_PROGRESS)).thenReturn(Optional.of(IN_PROGRESS));
        lenient().when(caseTypes.findFirstByNameIgnoreCase("Hợp đồng")).thenReturn(Optional.of(new CaseType(1L, "Hợp đồng")));
        lenient().when(caseTypes.findById(1L)).thenReturn(Optional.of(new CaseType(1L, "Hợp đồng")));
        lenient().when(caseTypes.save(any(CaseType.class))).thenAnswer(inv -> new CaseType(9L, ((CaseType) inv.getArgument(0)).getName()));
        lenient().when(users.findActiveIdByFullName("Nguyễn Văn An")).thenReturn(Optional.of(10L));
        lenient().when(users.findFullName(10L)).thenReturn(Optional.of("Nguyễn Văn An"));
        lenient().when(codes.next()).thenReturn("VV-2026-00009");
        lenient().when(cases.save(any(CaseFile.class))).thenAnswer(inv -> {
            CaseFile f = inv.getArgument(0);
            return f.getId() == null ? new CaseFile(99L, f.getCaseCode(), f.getStatus(), f.getAssigneeId(), f.getCreatedBy()) : f;
        });
        service = new CaseCommandService(cases, caseTypes, statuses, history, users, updates, workflow, lockGuard,
                codes, audit, CLOCK);
    }

    private static CaseSaveCommand form(String status, String assignee) {
        return new CaseSaveCommand("Tiêu đề", "Hợp đồng", status, assignee, DAY, "Mô tả", null);
    }

    private CaseFile existing(CaseStatus status, Long assigneeId) {
        CaseFile c = new CaseFile(1L, "VV-2026-00001", status, assigneeId, 10L);
        c.setTitle("Tiêu đề");
        c.setCaseTypeId(1L);
        c.setDescription("Mô tả");
        c.setReceivedDate(DAY);
        c.setPriority("Trung bình");
        lenient().when(cases.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(c));
        return c;
    }

    private static void assertFails(HttpStatus status, MessageCode code, Runnable r) {
        BusinessException ex = assertThrows(BusinessException.class, r::run);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    // ---------------- tao ho so ----------------

    @Test
    void create_startsAtNew_withGeneratedCode_andWritesHistory() {
        CaseCommandService.Saved saved = service.create(form(null, "Nguyễn Văn An"), MANAGER);

        assertEquals("VV-2026-00009", saved.code());
        ArgumentCaptor<CaseFile> file = ArgumentCaptor.forClass(CaseFile.class);
        verify(cases).save(file.capture());
        assertEquals(NEW, file.getValue().getStatus());
        assertEquals(10L, file.getValue().getAssigneeId());
        assertEquals(CaseCommandService.DEFAULT_PRIORITY, file.getValue().getPriority());
        ArgumentCaptor<ProcessingHistory> h = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(h.capture());
        assertEquals(HistoryActions.CREATE, h.getValue().getAction());
    }

    @Test
    void create_withStatusOtherThanNew_isConflict() {
        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E05, () -> service.create(form("Đã duyệt", null), MANAGER));
        verify(cases, never()).save(any());
    }

    @Test
    void create_byViewer_isForbiddenAndAudited() {
        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.create(form(null, null), VIEWER));
        verify(audit).record(13L, "CREATE_CASE", "CaseFile", null, AccessAuditLogger.DENIED);
        verify(cases, never()).save(any());
    }

    @Test
    void create_createsUnknownCategory_andRejectsBadData() {
        service.create(new CaseSaveCommand("T", "Loại mới", null, null, DAY, null, null), MANAGER);
        verify(caseTypes).save(any(CaseType.class));

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(new CaseSaveCommand(" ", "Hợp đồng", null, null, DAY, null, null), MANAGER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(new CaseSaveCommand("T", "Hợp đồng", null, null, LocalDate.of(2027, 1, 1), null, null), MANAGER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.create(form(null, "Không có người này"), MANAGER));
    }

    // ---------------- sua ho so ----------------

    @Test
    void update_changedFields_goThroughCaseUpdateService() {
        existing(IN_PROGRESS, 10L);

        service.update(1L, new CaseSaveCommand("Tiêu đề mới", "Hợp đồng", "Đang xử lý", "Nguyễn Văn An", DAY, "Mô tả", null), MANAGER);

        verify(updates).update(eq(1L), any(CaseUpdateCommand.class), eq(MANAGER));
        verify(workflow, never()).changeStatus(any(), any(), any(), any());
        verify(workflow, never()).reassign(any(), any(), any());
    }

    @Test
    void update_statusMoveToAssigned_usesAssign() {
        existing(NEW, null);

        service.update(1L, form("Đã phân công", "Nguyễn Văn An"), MANAGER);

        verify(workflow).assign(1L, 10L, MANAGER);
        verify(workflow, never()).reassign(any(), any(), any());
    }

    @Test
    void update_otherStatus_usesChangeStatus_andKeepsReason() {
        existing(PENDING, 11L);
        CaseSaveCommand cmd = new CaseSaveCommand("Tiêu đề", "Hợp đồng", "Đã duyệt", null, DAY, "Mô tả", "ok");

        service.update(1L, cmd, MANAGER);

        verify(workflow).changeStatus(1L, APPROVED.getId(), "ok", MANAGER);
    }

    @Test
    void update_assigneeChange_usesReassign() {
        existing(IN_PROGRESS, 11L);

        service.update(1L, form("Đang xử lý", "Nguyễn Văn An"), MANAGER);

        verify(workflow).reassign(1L, 10L, MANAGER);
    }

    @Test
    void update_closedCase_editingFieldsIsE12_butReopenIsAllowed() {
        existing(CLOSED, 10L);
        org.mockito.Mockito.doThrow(new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E12))
                .when(lockGuard).assertEditable(any(CaseFile.class));

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E12,
                () -> service.update(1L, new CaseSaveCommand("Đổi tiêu đề", "Hợp đồng", "Đã đóng", "Nguyễn Văn An", DAY, "Mô tả", null), MANAGER));
        verify(updates, never()).update(any(), any(), any());

        service.update(1L, new CaseSaveCommand("Tiêu đề", "Hợp đồng", "Đang xử lý", "Nguyễn Văn An", DAY, "Mô tả", "mở lại"), MANAGER);
        verify(workflow).changeStatus(1L, IN_PROGRESS.getId(), "mở lại", MANAGER);
    }

    @Test
    void update_nothingChanged_writesNothing() {
        existing(IN_PROGRESS, 10L);

        service.update(1L, form("Đang xử lý", "Nguyễn Văn An"), MANAGER);

        verify(updates, never()).update(any(), any(), any());
        verify(workflow, never()).changeStatus(any(), any(), any(), any());
        verify(workflow, never()).reassign(any(), any(), any());
    }

    @Test
    void update_unknownCase_is404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(77L)).thenReturn(Optional.empty());
        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.update(77L, form(null, null), MANAGER));
    }
}
