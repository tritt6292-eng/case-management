package vn.casevault.attachment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAttachmentStore implements AttachmentStore {

    private final JdbcTemplate jdbc;

    public JdbcAttachmentStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(NewAttachment a) {
        Long id = jdbc.queryForObject(
                "INSERT INTO attachments (case_file_id, previous_version_id, original_name, stored_name, file_type, "
                        + "file_size, file_hash, description, uploaded_by, uploaded_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                a.caseFileId(), a.previousVersionId(), a.originalName(), a.storedName(), a.fileType(),
                a.fileSize(), a.fileHash(), a.description(), a.uploadedBy(),
                OffsetDateTime.ofInstant(a.uploadedAt(), ZoneOffset.UTC));
        return id;
    }

    @Override
    public List<AttachmentItem> listByCase(Long caseId) {
        return jdbc.query(
                "SELECT a.id, a.case_file_id, a.original_name, a.file_type, a.file_size, a.file_hash, a.description, "
                        + "u.full_name AS uploaded_by_name, a.uploaded_at, a.previous_version_id "
                        + "FROM attachments a JOIN users u ON u.id = a.uploaded_by "
                        + "WHERE a.case_file_id = ? AND a.deleted_at IS NULL "
                        + "ORDER BY a.uploaded_at DESC, a.id DESC",
                JdbcAttachmentStore::mapItem, caseId);
    }

    @Override
    public Optional<AttachmentRecord> findById(Long id) {
        return jdbc.query(
                "SELECT a.id, a.case_file_id, a.original_name, a.stored_name, a.file_type, a.file_size, a.file_hash "
                        + "FROM attachments a JOIN case_files c ON c.id = a.case_file_id "
                        + "WHERE a.id = ? AND a.deleted_at IS NULL AND c.deleted_at IS NULL",
                (rs, i) -> new AttachmentRecord(rs.getLong("id"), rs.getLong("case_file_id"),
                        rs.getString("original_name"), rs.getString("stored_name"), rs.getString("file_type"),
                        rs.getLong("file_size"), rs.getString("file_hash")),
                id).stream().findFirst();
    }

    @Override
    public boolean existsInCase(Long attachmentId, Long caseId) {
        Long n = jdbc.queryForObject(
                "SELECT count(*) FROM attachments WHERE id = ? AND case_file_id = ? AND deleted_at IS NULL",
                Long.class, attachmentId, caseId);
        return n != null && n > 0;
    }

    private static AttachmentItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        long previous = rs.getLong("previous_version_id");
        Long previousId = rs.wasNull() ? null : previous;
        String type = rs.getString("file_type");
        return new AttachmentItem(rs.getLong("id"), rs.getLong("case_file_id"), rs.getString("original_name"), type,
                rs.getLong("file_size"), rs.getString("file_hash"), rs.getString("description"),
                rs.getString("uploaded_by_name"),
                rs.getObject("uploaded_at", OffsetDateTime.class).toInstant(), previousId,
                AttachmentRules.isImage(type));
    }
}
