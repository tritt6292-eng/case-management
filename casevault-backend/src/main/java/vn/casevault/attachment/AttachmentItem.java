package vn.casevault.attachment;

import java.time.Instant;

/** Mot tai lieu trong danh sach cua ho so (FR-ATT-05). previewable = anh co the xem truoc. */
public record AttachmentItem(Long id, Long caseId, String originalName, String fileType, long fileSize,
                             String fileHash, String description, String uploadedBy, Instant uploadedAt,
                             Long previousVersionId, boolean previewable) {
}
