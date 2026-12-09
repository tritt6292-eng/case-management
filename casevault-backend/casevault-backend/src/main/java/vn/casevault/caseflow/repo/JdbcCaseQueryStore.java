package vn.casevault.caseflow.repo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.casevault.caseflow.service.CaseDetail;
import vn.casevault.caseflow.service.CaseHistoryItem;
import vn.casevault.caseflow.service.CaseListItem;
import vn.casevault.caseflow.service.CaseStats;
import vn.casevault.caseflow.service.StatusNames;
import vn.casevault.common.PageResult;
import vn.casevault.common.Sql;

/** Truy van tham so hoa (NFR-SEC-05). Danh sach sap theo ma noi bo tang dan, giong thu tu tren frontend. */
@Repository
public class JdbcCaseQueryStore implements CaseQueryStore {

    private static final String FROM = """
             FROM case_files c
             JOIN case_types t ON t.id = c.case_type_id
             JOIN case_statuses s ON s.id = c.status_id
             LEFT JOIN users u ON u.id = c.assignee_id
            """;

    private static final RowMapper<CaseListItem> LIST_MAPPER = (rs, i) -> new CaseListItem(
            rs.getLong("id"), rs.getString("case_code"), rs.getString("title"), rs.getString("category"),
            rs.getString("status"), rs.getString("assignee"), rs.getObject("received_date", LocalDate.class));

    private static final RowMapper<CaseDetail> DETAIL_MAPPER = (rs, i) -> {
        OffsetDateTime updated = rs.getObject("updated_at", OffsetDateTime.class);
        return new CaseDetail(
                rs.getLong("id"), rs.getString("case_code"), rs.getString("title"), rs.getString("category"),
                rs.getString("status"), rs.getString("assignee"), rs.getObject("received_date", LocalDate.class),
                rs.getString("description"), updated == null ? null : updated.toInstant());
    };

    private final JdbcTemplate jdbc;

    public JdbcCaseQueryStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<CaseListItem> search(String keyword, String status, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE c.deleted_at IS NULL");
        List<Object> args = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            where.append(" AND s.name = ?");
            args.add(status);
        }
        String pattern = Sql.containsPattern(keyword);
        if (pattern != null) {
            where.append(" AND lower(c.case_code || ' ' || c.title || ' ' || coalesce(u.full_name, '')) LIKE ? ESCAPE '\\'");
            args.add(pattern);
        }

        Long total = jdbc.queryForObject("SELECT COUNT(*)" + FROM + where, Long.class, args.toArray());
        long totalElements = total == null ? 0 : total;

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((long) page * size);
        List<CaseListItem> items = jdbc.query(
                "SELECT c.id, c.case_code, c.title, t.name AS category, s.name AS status, u.full_name AS assignee, "
                        + "c.received_date" + FROM + where + " ORDER BY c.id LIMIT ? OFFSET ?",
                LIST_MAPPER, pageArgs.toArray());

        int totalPages = (int) ((totalElements + size - 1) / size);
        return new PageResult<>(items, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<CaseDetail> findById(Long id) {
        List<CaseDetail> rows = jdbc.query(
                "SELECT c.id, c.case_code, c.title, t.name AS category, s.name AS status, u.full_name AS assignee, "
                        + "c.received_date, c.description, c.updated_at" + FROM
                        + " WHERE c.deleted_at IS NULL AND c.id = ?",
                DETAIL_MAPPER, id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public CaseStats stats() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) AS total, "
                        + "COUNT(*) FILTER (WHERE s.name = ?) AS in_progress, "
                        + "COUNT(*) FILTER (WHERE s.name = ?) AS pending_review, "
                        + "COUNT(*) FILTER (WHERE s.name = ?) AS closed"
                        + " FROM case_files c JOIN case_statuses s ON s.id = c.status_id WHERE c.deleted_at IS NULL",
                (rs, i) -> new CaseStats(rs.getLong("total"), rs.getLong("in_progress"),
                        rs.getLong("pending_review"), rs.getLong("closed")),
                StatusNames.IN_PROGRESS, StatusNames.PENDING_REVIEW, StatusNames.CLOSED);
    }

    @Override
    public List<CaseHistoryItem> history(Long caseId) {
        return jdbc.query("""
                SELECT h.id, h.performed_at, u.full_name AS performed_by, h.action, h.content,
                       os.name AS old_status, ns.name AS new_status
                FROM processing_history h
                JOIN users u ON u.id = h.performed_by
                LEFT JOIN case_statuses os ON os.id = h.old_status_id
                LEFT JOIN case_statuses ns ON ns.id = h.new_status_id
                WHERE h.case_file_id = ?
                ORDER BY h.performed_at, h.id
                """,
                (rs, i) -> {
                    Instant at = rs.getObject("performed_at", OffsetDateTime.class).toInstant();
                    return new CaseHistoryItem(rs.getLong("id"), at, rs.getString("performed_by"),
                            rs.getString("action"), rs.getString("content"),
                            rs.getString("old_status"), rs.getString("new_status"));
                },
                caseId);
    }

    @Override
    public List<String> statusNames() {
        return jdbc.queryForList("SELECT name FROM case_statuses ORDER BY sort_order", String.class);
    }

    @Override
    public List<String> categoryNames() {
        return jdbc.queryForList("SELECT name FROM case_types ORDER BY name", String.class);
    }
}
