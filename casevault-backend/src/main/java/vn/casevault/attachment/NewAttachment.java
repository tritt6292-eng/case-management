package vn.casevault.attachment;

import java.time.Instant;

/** Du lieu ghi mot tai lieu moi vao bang attachments. */
public record NewAttachment(Long caseFileId, Long previousVersionId, String originalName, String storedName,
                            String fileType, long fileSize, String fileHash, String description,
                            Long uploadedBy, Instant uploadedAt) {
}
