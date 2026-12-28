package vn.casevault.api;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.casevault.attachment.AttachmentFile;
import vn.casevault.attachment.AttachmentItem;
import vn.casevault.attachment.AttachmentService;
import vn.casevault.attachment.IncomingFile;
import vn.casevault.common.MessageCode;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/**
 * Tai lieu cua ho so (UC-ATT-01 den 03).
 *  GET  /api/cases/{id}/attachments           danh sach
 *  POST /api/cases/{id}/attachments           tai len (multipart: files, previousVersionId?, description?)
 *  GET  /api/attachments/{id}/preview         xem truoc anh (inline)
 *  GET  /api/attachments/{id}/download        tai xuong; header X-File-Integrity: OK | MISMATCH (MSG-W01)
 * Khong co route xoa hoac ghi de tai lieu (BR-06, FR-ATT-07).
 */
@RestController
public class AttachmentApiController {

    public record UploadResult(List<AttachmentItem> items, String code, String message) {
    }

    private final AttachmentService attachments;
    private final ActorResolver actors;
    private final ApiSupport support;

    public AttachmentApiController(AttachmentService attachments, ActorResolver actors, ApiSupport support) {
        this.attachments = attachments;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping("/api/cases/{id}/attachments")
    public List<AttachmentItem> list(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return attachments.list(id, actors.actor(user));
    }

    @PostMapping(value = "/api/cases/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResult> upload(@PathVariable Long id,
                                               @RequestParam("files") List<MultipartFile> files,
                                               @RequestParam(required = false) Long previousVersionId,
                                               @RequestParam(required = false) String description,
                                               @AuthenticationPrincipal AppUserDetails user) {
        List<IncomingFile> incoming = files.stream()
                .map(f -> new IncomingFile(f.getOriginalFilename(), f.getSize(), f::getInputStream))
                .toList();
        List<AttachmentItem> saved = attachments.upload(id, incoming, previousVersionId, description, actors.actor(user));
        ApiMessage message = support.message(MessageCode.MSG_S03, saved.size());
        return ResponseEntity.status(HttpStatus.CREATED).body(new UploadResult(saved, message.code(), message.message()));
    }

    @GetMapping("/api/attachments/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        AttachmentFile file = attachments.preview(id, actors.actor(user));
        return respond(file, ContentDisposition.inline());
    }

    @GetMapping("/api/attachments/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        AttachmentFile file = attachments.download(id, actors.actor(user));
        return respond(file, ContentDisposition.attachment());
    }

    private static ResponseEntity<Resource> respond(AttachmentFile file, ContentDisposition.Builder disposition) {
        ContentDisposition cd = disposition.filename(file.originalName(), StandardCharsets.UTF_8).build();
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-File-Integrity", file.integrityOk() ? "OK" : "MISMATCH");
        if (!file.integrityOk()) {
            builder.header("X-Message-Code", MessageCode.MSG_W01.key());
        }
        return builder.body(new FileSystemResource(file.path()));
    }
}
