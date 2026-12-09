package vn.casevault.audit;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.casevault.common.PageResult;

/** Truy van tham so hoa (NFR-SEC-05). Moi nhat truoc (FR-AUDIT-03). */
@Repository
public class JdbcAuditLogStore implements AuditLogStore {

    private static final String COLUMNS =
            "id, created_at, user_id, username_attempted, action, object_type, object_id, result, ip_address";

    private static final RowMapper<AuditLogItem> MAPPER = (rs, i) -> new AuditLogItem(
            rs.getLong("id"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            rs.getObject("user_id", Long.class),
            rs.getString("username_attempted"),
            rs.getString("action"),
            rs.getString("object_type"),
            rs.getObject("object_id", Long.class),
            rs.getString("result"),
            rs.getString("ip_address"));

    private final JdbcTemplate jdbc;

    public JdbcAuditLogStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insert(AuditEvent e, Instant createdAt) {
        jdbc.update("INSERT INTO audit_logs (created_at, user_id, username_attempted, action, "
                        + "object_type, object_id, result, ip_address) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                utc(createdAt), e.userId(), e.usernameAttempted(), e.action(),
                e.objectType(), e.objectId(), e.result(), e.ipAddress());
    }

    @Override
    public PageResult<AuditLogItem> search(AuditLogFilter f, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (f.userId() != null) {
            where.append(" AND user_id = ?");
            args.add(f.userId());
        }
        if (f.username() != null) {
            where.append(" AND lower(username_attempted) = lower(?)");
            args.add(f.username());
        }
        if (f.from() != null) {
            where.append(" AND created_at >= ?");
            args.add(utc(f.from()));
        }
        if (f.to() != null) {
            where.append(" AND created_at <= ?");
            args.add(utc(f.to()));
        }
        if (f.action() != null) {
            where.append(" AND action = ?");
            args.add(f.action());
        }
        if (f.result() != null) {
            where.append(" AND result = ?");
            args.add(f.result());
        }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs" + where, Long.class, args.toArray());
        long totalElements = total == null ? 0 : total;

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((long) page * size);
        List<AuditLogItem> items = jdbc.query("SELECT " + COLUMNS + " FROM audit_logs" + where
                + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?", MAPPER, pageArgs.toArray());

        int totalPages = (int) ((totalElements + size - 1) / size);
        return new PageResult<>(items, page, size, totalElements, totalPages);
    }

    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
