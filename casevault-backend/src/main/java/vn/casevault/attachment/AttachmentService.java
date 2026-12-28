package vn.casevault.attachment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.service.CaseLockGuard;
import vn.casevault.caseflow.service.HistoryActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * Module tai lieu (UC-ATT-01 den 03). Thu tu kiem tra khop CaseWorkflowService: ho so ton tai (404)
 * -> quyen (403) -> ho so da dong (409) -> du lieu (400, 413, 415).
 * Tai len: kiem tra tat ca tep truoc, moi luu tep nao (tat ca hoac khong); moi tep la mot ban ghi moi,
 * khong ghi de (FR-ATT-07); ghi lich su (FR-HIST-01) va nhat ky (FR-AUDIT-01).
 */
@Service
public class AttachmentService {

    private static final String OBJECT_CASE = "CaseFile";
    private static final String OBJECT_ATTACHMENT = "Attachment";
    private static final int MAX_DESCRIPTION = 500;

    private final CaseFileRepository cases;
    private final CaseLockGuard lockGuard;
    private final AccessGuard guard;
    private final AttachmentStore store;
    private final LocalFileStorage storage;
    private final AttachmentSettings settings;
    private final ProcessingHistoryRepository history;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public AttachmentService(CaseFileRepository cases, CaseLockGuard lockGuard, AccessGuard guard,
                             AttachmentStore store, LocalFileStorage storage, AttachmentSettings settings,
                             ProcessingHistoryRepository history, AccessAuditLogger audit, Clock clock) {
        this.cases = cases;
        this.lockGuard = lockGuard;
        this.guard = guard;
        this.store = store;
        this.storage = storage;
        this.settings = settings;
        this.history = history;
        this.audit = audit;
        this.clock = clock;
    }

    /** Tep da qua kiem tra, san sang luu. */
    private record Checked(IncomingFile file, String safeName, String extension) {
    }

    // ------------------------------------------------------------------ danh sach

    // Khong dung readOnly: ban ghi nhat ky SUCCESS tham gia giao dich nay va can ghi duoc (xem DbAccessAuditLogger)
    @Transactional
    public List<AttachmentItem> list(Long caseId, Actor actor) {
        loadCase(caseId);
        guard.require(actor, PermissionCodes.CASE_READ, AuditActions.VIEW_ATTACHMENTS, OBJECT_CASE, caseId);
        audit.record(actor.userId(), AuditActions.VIEW_ATTACHMENTS, OBJECT_CASE, caseId, AccessAuditLogger.SUCCESS);
        return store.listByCase(caseId);
    }

    // ------------------------------------------------------------------ tai len

    @Transactional
    public List<AttachmentItem> upload(Long caseId, List<IncomingFile> files, Long previousVersionId,
                                       String description, Actor actor) {
        CaseFile c = loadCase(caseId);
        guard.require(actor, PermissionCodes.ATTACHMENT_UPLOAD, AuditActions.UPLOAD_ATTACHMENT, OBJECT_CASE, caseId);
        lockGuard.assertEditable(c);
        requireOwnerIfOwnOnly(actor, PermissionCodes.ATTACHMENT_UPLOAD, c, AuditActions.UPLOAD_ATTACHMENT);

        if (files == null || files.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        String desc = cleanDescription(description);
        if (previousVersionId != null) {
            // phien ban moi chi cho mot tep, va ban cu phai thuoc cung ho so
            if (files.size() != 1 || !store.existsInCase(previousVersionId, caseId)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
            }
        }

        List<Checked> checked = new ArrayList<>();
        for (IncomingFile f : files) {
            checked.add(check(f));
        }

        List<String> written = new ArrayList<>();
        cleanupWhenNotCommitted(written);
        Set<Long> newIds = new HashSet<>();
        try {
            for (Checked ch : checked) {
                LocalFileStorage.Stored stored = save(ch);
                written.add(stored.storedName());
                Instant now = Instant.now(clock);
                long id = store.insert(new NewAttachment(caseId, previousVersionId, ch.safeName(), stored.storedName(),
                        ch.extension(), stored.size(), stored.sha256(), desc, actor.userId(), now));
                newIds.add(id);
                history.save(new ProcessingHistory(caseId, actor.userId(), now, HistoryActions.UPLOAD_ATTACHMENT,
                        historyText(ch.safeName(), previousVersionId), null, null));
                audit.record(actor.userId(), AuditActions.UPLOAD_ATTACHMENT, OBJECT_ATTACHMENT, id,
                        AccessAuditLogger.SUCCESS);
            }
        } catch (RuntimeException e) {
            written.forEach(storage::deleteQuietly);   // khong de tep mo coi khi ghi CSDL that bai
            throw e;
        }
        List<AttachmentItem> result = new ArrayList<>();
        for (AttachmentItem item : store.listByCase(caseId)) {
            if (newIds.contains(item.id())) {
                result.add(item);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ tai xuong, xem truoc

    /** Tai xuong: kiem tra quyen o may chu, so ma bam, ghi nhat ky ca khi ma bam khong khop (UC-ATT-03). */
    @Transactional
    public AttachmentFile download(Long attachmentId, Actor actor) {
        guard.require(actor, PermissionCodes.ATTACHMENT_DOWNLOAD, AuditActions.DOWNLOAD_ATTACHMENT,
                OBJECT_ATTACHMENT, attachmentId);
        AttachmentRecord r = find(attachmentId, AuditActions.DOWNLOAD_ATTACHMENT, actor);
        if (actor.isOwnOnly(PermissionCodes.ATTACHMENT_DOWNLOAD)) {
            requireOwnerIfOwnOnly(actor, PermissionCodes.ATTACHMENT_DOWNLOAD, loadCase(r.caseFileId()),
                    AuditActions.DOWNLOAD_ATTACHMENT);
        }
        Path path = existingFile(r, AuditActions.DOWNLOAD_ATTACHMENT, actor);
        boolean intact;
        try {
            intact = r.fileHash().equals(storage.sha256Of(path));
        } catch (IOException e) {
            audit.record(actor.userId(), AuditActions.DOWNLOAD_ATTACHMENT, OBJECT_ATTACHMENT, r.id(),
                    AccessAuditLogger.FAILURE);
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, MessageCode.MSG_E99);
        }
        audit.record(actor.userId(), AuditActions.DOWNLOAD_ATTACHMENT, OBJECT_ATTACHMENT, r.id(),
                AccessAuditLogger.SUCCESS);
        return new AttachmentFile(path, r.originalName(), AttachmentRules.contentTypeOf(r.fileType()),
                r.fileSize(), intact);
    }

    /** Xem truoc anh (nguoi chi doc duoc xem nhung khong tai xuong, SRS muc 7). Chi ho tro anh. */
    @Transactional
    public AttachmentFile preview(Long attachmentId, Actor actor) {
        guard.require(actor, PermissionCodes.CASE_READ, AuditActions.VIEW_ATTACHMENTS, OBJECT_ATTACHMENT, attachmentId);
        AttachmentRecord r = find(attachmentId, AuditActions.VIEW_ATTACHMENTS, actor);
        if (!AttachmentRules.isImage(r.fileType())) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08);
        }
        Path path = existingFile(r, AuditActions.VIEW_ATTACHMENTS, actor);
        audit.record(actor.userId(), AuditActions.VIEW_ATTACHMENTS, OBJECT_ATTACHMENT, r.id(),
                AccessAuditLogger.SUCCESS);
        return new AttachmentFile(path, r.originalName(), AttachmentRules.contentTypeOf(r.fileType()),
                r.fileSize(), true);
    }

    // ------------------------------------------------------------------ noi bo

    private CaseFile loadCase(Long caseId) {
        return cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
    }

    private AttachmentRecord find(Long attachmentId, String auditAction, Actor actor) {
        Optional<AttachmentRecord> found = store.findById(attachmentId);
        if (found.isEmpty()) {
            audit.record(actor.userId(), auditAction, OBJECT_ATTACHMENT, attachmentId, AccessAuditLogger.FAILURE);
            throw new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
        }
        return found.get();
    }

    private Path existingFile(AttachmentRecord r, String auditAction, Actor actor) {
        Path path = storage.resolve(r.storedName());
        if (!Files.isRegularFile(path)) {
            audit.record(actor.userId(), auditAction, OBJECT_ATTACHMENT, r.id(), AccessAuditLogger.FAILURE);
            throw new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
        }
        return path;
    }

    /** Quyen ◐ (own_only): ho so phai do minh tao hoac duoc giao. */
    private void requireOwnerIfOwnOnly(Actor actor, String permission, CaseFile c, String auditAction) {
        if (actor.isOwnOnly(permission) && !c.isOwnedBy(actor.userId())) {
            audit.record(actor.userId(), auditAction, OBJECT_CASE, c.getId(), AccessAuditLogger.DENIED);
            throw new BusinessException(HttpStatus.FORBIDDEN, MessageCode.MSG_E04);
        }
    }

    private Checked check(IncomingFile f) {
        String safe = AttachmentRules.sanitizeName(f.originalName());
        if (safe == null || f.size() <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        String ext = AttachmentRules.extensionOf(safe);
        if (ext == null || !settings.allowedTypes().contains(ext)) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08);
        }
        if (f.size() > settings.maxSizeBytes()) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, MessageCode.MSG_E09);
        }
        byte[] head;
        try (InputStream in = f.opener().open()) {
            head = in.readNBytes(AttachmentRules.SIGNATURE_BYTES);
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, MessageCode.MSG_E99);
        }
        if (!AttachmentRules.signatureMatches(ext, head, head.length)) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, MessageCode.MSG_E08);
        }
        return new Checked(f, safe, ext);
    }

    private LocalFileStorage.Stored save(Checked ch) {
        try (InputStream in = ch.file().opener().open()) {
            return storage.store(in, ch.extension(), settings.maxSizeBytes());
        } catch (LocalFileStorage.TooLargeException e) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, MessageCode.MSG_E09);
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, MessageCode.MSG_E99);
        }
    }

    /** Neu giao dich khong commit (ke ca loi luc commit) thi xoa cac tep vua ghi. */
    private void cleanupWhenNotCommitted(List<String> written) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    written.forEach(storage::deleteQuietly);
                }
            }
        });
    }

    private static String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String text = description.strip();
        if (text.length() > MAX_DESCRIPTION) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        return text;
    }

    private static String historyText(String name, Long previousVersionId) {
        String text = "Tải lên tài liệu: " + name;
        return previousVersionId == null ? text : text + " (phiên bản mới của tài liệu #" + previousVersionId + ")";
    }
}
