package vn.casevault.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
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
import vn.casevault.caseflow.service.CaseLockGuard;
import vn.casevault.caseflow.service.HistoryActions;
import vn.casevault.caseflow.service.StatusNames;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;

/** UC-ATT-01 den 03: thu tu kiem tra, tat ca-hoac-khong, khong ghi de, so ma bam, nhat ky. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttachmentServiceTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-14T03:00:00Z"), ZoneOffset.UTC);
    static final long CASE_ID = 1L;

    static final CaseStatus IN_PROGRESS = new CaseStatus(3L, StatusNames.IN_PROGRESS, 3, false);
    static final CaseStatus CLOSED = new CaseStatus(6L, StatusNames.CLOSED, 6, true);

    // Quan ly: du quyen; Nguoi xem: chi doc (SRS muc 7)
    static final Actor MANAGER = new Actor(10L,
            Set.of("CASE_READ", "ATTACHMENT_UPLOAD", "ATTACHMENT_DOWNLOAD", "CASE_NOTE"), Set.of());
    static final Actor VIEWER = new Actor(13L, Set.of("CASE_READ"), Set.of());

    static final byte[] PDF = "%PDF-1.7\nnoi dung thu".getBytes();
    static final byte[] EXE = {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0};

    @TempDir
    Path dir;

    @Mock CaseFileRepository cases;
    @Mock AttachmentStore store;
    @Mock ProcessingHistoryRepository history;
    @Mock AccessAuditLogger audit;

    LocalFileStorage storage;
    AttachmentService service;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(dir.toString());
        AttachmentSettings settings = new AttachmentSettings(1_000, "jpg,jpeg,png,pdf,docx,xlsx");
        lenient().when(store.insert(any(NewAttachment.class))).thenReturn(7L);
        service = new AttachmentService(cases, new CaseLockGuard(cases), new AccessGuard(audit), store, storage,
                settings, history, audit, CLOCK);
    }

    private CaseFile caseIn(CaseStatus status) {
        CaseFile c = new CaseFile(CASE_ID, "VV-2026-00001", status, 20L, 11L);
        lenient().when(cases.findByIdAndDeletedAtIsNull(CASE_ID)).thenReturn(Optional.of(c));
        return c;
    }

    private static IncomingFile file(String name, byte[] content) {
        return new IncomingFile(name, content.length, () -> new ByteArrayInputStream(content));
    }

    private static void assertFails(HttpStatus status, MessageCode code, org.junit.jupiter.api.function.Executable e) {
        BusinessException ex = assertThrows(BusinessException.class, e);
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
    }

    private long filesInStorage() throws Exception {
        try (Stream<Path> s = Files.list(dir)) {
            return s.count();
        }
    }

    // ---------------- tai len ----------------

    @Test
    void upload_savesFileHashHistoryAndAudit() throws Exception {
        caseIn(IN_PROGRESS);

        service.upload(CASE_ID, List.of(file("Biên bản.pdf", PDF)), null, "ban chinh", MANAGER);

        ArgumentCaptor<NewAttachment> captor = ArgumentCaptor.forClass(NewAttachment.class);
        verify(store).insert(captor.capture());
        NewAttachment a = captor.getValue();
        assertEquals("Biên bản.pdf", a.originalName());
        assertEquals("pdf", a.fileType());
        assertEquals(PDF.length, a.fileSize());
        assertEquals(64, a.fileHash().length());
        assertEquals(10L, a.uploadedBy());
        assertEquals("ban chinh", a.description());
        assertTrue(Files.exists(storage.resolve(a.storedName())));
        assertEquals(a.fileHash(), storage.sha256Of(storage.resolve(a.storedName())));

        ArgumentCaptor<ProcessingHistory> h = ArgumentCaptor.forClass(ProcessingHistory.class);
        verify(history).save(h.capture());
        assertEquals(HistoryActions.UPLOAD_ATTACHMENT, h.getValue().getAction());
        verify(audit).record(10L, AuditActions.UPLOAD_ATTACHMENT, "Attachment", 7L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void upload_withoutPermission_isDeniedAndStoresNothing() throws Exception {
        caseIn(IN_PROGRESS);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04,
                () -> service.upload(CASE_ID, List.of(file("a.pdf", PDF)), null, null, VIEWER));

        verify(audit).record(13L, AuditActions.UPLOAD_ATTACHMENT, "CaseFile", CASE_ID, AccessAuditLogger.DENIED);
        verify(store, never()).insert(any());
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_toClosedCase_returnsMsgE12() throws Exception {
        caseIn(CLOSED);

        assertFails(HttpStatus.CONFLICT, MessageCode.MSG_E12,
                () -> service.upload(CASE_ID, List.of(file("a.pdf", PDF)), null, null, MANAGER));

        verify(store, never()).insert(any());
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_unknownCase_returns404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404,
                () -> service.upload(99L, List.of(file("a.pdf", PDF)), null, null, MANAGER));
    }

    @Test
    void upload_disallowedExtension_returnsMsgE08() throws Exception {
        caseIn(IN_PROGRESS);

        assertFails(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08,
                () -> service.upload(CASE_ID, List.of(file("virus.exe", EXE)), null, null, MANAGER));
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_executableRenamedToPdf_returnsMsgE08() throws Exception {
        caseIn(IN_PROGRESS);

        assertFails(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08,
                () -> service.upload(CASE_ID, List.of(file("tai-lieu.pdf", EXE)), null, null, MANAGER));
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_overSizeLimit_returnsMsgE09() throws Exception {
        caseIn(IN_PROGRESS);
        byte[] big = new byte[1_001];
        System.arraycopy("%PDF-".getBytes(), 0, big, 0, 5);

        assertFails(HttpStatus.PAYLOAD_TOO_LARGE, MessageCode.MSG_E09,
                () -> service.upload(CASE_ID, List.of(file("lon.pdf", big)), null, null, MANAGER));
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_noFilesOrEmptyFile_returnsMsgE10() {
        caseIn(IN_PROGRESS);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.upload(CASE_ID, List.of(), null, null, MANAGER));
        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.upload(CASE_ID, List.of(new IncomingFile("a.pdf", 0, () -> new ByteArrayInputStream(new byte[0]))),
                        null, null, MANAGER));
    }

    @Test
    void upload_oneInvalidFile_savesNoneOfThem() throws Exception {
        caseIn(IN_PROGRESS);

        assertFails(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08,
                () -> service.upload(CASE_ID, List.of(file("tot.pdf", PDF), file("xau.pdf", EXE)), null, null, MANAGER));

        verify(store, never()).insert(any());
        assertEquals(0, filesInStorage());   // tat ca hoac khong
    }

    @Test
    void upload_databaseFailure_removesWrittenFile() throws Exception {
        caseIn(IN_PROGRESS);
        lenient().when(store.insert(any(NewAttachment.class))).thenThrow(new IllegalStateException("db"));

        assertThrows(IllegalStateException.class,
                () -> service.upload(CASE_ID, List.of(file("a.pdf", PDF)), null, null, MANAGER));

        assertEquals(0, filesInStorage());   // khong de tep mo coi, khong ghi lich su
        verify(history, never()).save(any());
    }

    @Test
    void upload_newVersionOfAttachmentFromAnotherCase_returnsMsgE10() throws Exception {
        caseIn(IN_PROGRESS);
        lenient().when(store.existsInCase(5L, CASE_ID)).thenReturn(false);

        assertFails(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10,
                () -> service.upload(CASE_ID, List.of(file("a.pdf", PDF)), 5L, null, MANAGER));
        assertEquals(0, filesInStorage());
    }

    @Test
    void upload_newVersion_isNewRecordPointingToPreviousOne() throws Exception {
        caseIn(IN_PROGRESS);
        lenient().when(store.existsInCase(5L, CASE_ID)).thenReturn(true);

        service.upload(CASE_ID, List.of(file("a.pdf", PDF)), 5L, null, MANAGER);

        ArgumentCaptor<NewAttachment> captor = ArgumentCaptor.forClass(NewAttachment.class);
        verify(store).insert(captor.capture());
        assertEquals(5L, captor.getValue().previousVersionId());
    }

    // ---------------- tai xuong, xem truoc ----------------

    private AttachmentRecord storedRecord(String ext, byte[] content, String hash) throws Exception {
        LocalFileStorage.Stored s = storage.store(new ByteArrayInputStream(content), ext, 1_000_000);
        AttachmentRecord r = new AttachmentRecord(7L, CASE_ID, "tai-lieu." + ext, s.storedName(), ext, content.length,
                hash != null ? hash : s.sha256());
        lenient().when(store.findById(7L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void download_withoutPermission_isDenied() throws Exception {
        storedRecord("pdf", PDF, null);

        assertFails(HttpStatus.FORBIDDEN, MessageCode.MSG_E04, () -> service.download(7L, VIEWER));

        verify(audit).record(13L, AuditActions.DOWNLOAD_ATTACHMENT, "Attachment", 7L, AccessAuditLogger.DENIED);
    }

    @Test
    void download_intactFile_isLoggedAndMarkedOk() throws Exception {
        storedRecord("pdf", PDF, null);

        AttachmentFile f = service.download(7L, MANAGER);

        assertTrue(f.integrityOk());
        assertEquals("application/pdf", f.contentType());
        verify(audit).record(10L, AuditActions.DOWNLOAD_ATTACHMENT, "Attachment", 7L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void download_hashMismatch_stillReturnsFileButWarnsAndLogs() throws Exception {
        storedRecord("pdf", PDF, "a".repeat(64));

        AttachmentFile f = service.download(7L, MANAGER);

        assertFalse(f.integrityOk());   // MSG-W01
        verify(audit).record(10L, AuditActions.DOWNLOAD_ATTACHMENT, "Attachment", 7L, AccessAuditLogger.SUCCESS);
    }

    @Test
    void download_missingRecordOrFile_returns404AndLogsFailure() throws Exception {
        lenient().when(store.findById(8L)).thenReturn(Optional.empty());
        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.download(8L, MANAGER));
        verify(audit).record(10L, AuditActions.DOWNLOAD_ATTACHMENT, "Attachment", 8L, AccessAuditLogger.FAILURE);

        AttachmentRecord r = storedRecord("pdf", PDF, null);
        Files.delete(storage.resolve(r.storedName()));
        assertFails(HttpStatus.NOT_FOUND, MessageCode.ERR_404, () -> service.download(7L, MANAGER));
    }

    @Test
    void preview_viewerCanSeeImagesButNotOtherTypes() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        storedRecord("png", png, null);

        AttachmentFile f = service.preview(7L, VIEWER);   // Nguoi xem chi can CASE_READ
        assertEquals("image/png", f.contentType());
        verify(audit).record(13L, AuditActions.VIEW_ATTACHMENTS, "Attachment", 7L, AccessAuditLogger.SUCCESS);

        storedRecord("pdf", PDF, null);
        assertFails(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08, () -> service.preview(7L, VIEWER));
    }

    @Test
    void list_requiresReadAndWritesViewAudit() {
        caseIn(IN_PROGRESS);

        service.list(CASE_ID, VIEWER);

        verify(store).listByCase(CASE_ID);
        verify(audit).record(13L, AuditActions.VIEW_ATTACHMENTS, "CaseFile", CASE_ID, AccessAuditLogger.SUCCESS);
        verify(store, never()).insert(any());
        verify(history, never()).save(any());
    }
}
