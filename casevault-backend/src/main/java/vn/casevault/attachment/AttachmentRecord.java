package vn.casevault.attachment;

/** Thong tin can de tra tep ve (tai xuong, xem truoc). */
public record AttachmentRecord(Long id, Long caseFileId, String originalName, String storedName,
                               String fileType, long fileSize, String fileHash) {
}
