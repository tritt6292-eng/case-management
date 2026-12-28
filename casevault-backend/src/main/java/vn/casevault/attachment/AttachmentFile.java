package vn.casevault.attachment;

import java.nio.file.Path;

/** Tep san sang tra ve cho nguoi dung. integrityOk=false khi ma bam khong khop luc tai len (FR-ATT-08, MSG-W01). */
public record AttachmentFile(Path path, String originalName, String contentType, long size, boolean integrityOk) {
}
