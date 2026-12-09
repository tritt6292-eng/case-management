package vn.casevault.records;

import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import vn.casevault.common.PageResult;
import vn.casevault.common.Sql;

@Repository
public class JdbcSubjectStore implements SubjectStore {

    private static final String CASE_COUNT = "(SELECT COUNT(*) FROM case_subjects cs "
            + "JOIN case_files c ON c.id = cs.case_file_id AND c.deleted_at IS NULL WHERE cs.subject_id = s.id)";

    private static final RowMapper<SubjectRow> ROW = (rs, i) -> new SubjectRow(
            rs.getLong("id"), rs.getString("subject_type"), rs.getString("name"),
            rs.getObject("birth_date", LocalDate.class), rs.getString("id_number"),
            rs.getString("address"), rs.getString("note"));

    private final JdbcTemplate jdbc;

    public JdbcSubjectStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<SubjectListItem> search(String keyword, boolean includeIdNumber, String type, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE s.deleted_at IS NULL");
        List<Object> args = new ArrayList<>();
        if (type != null && !type.isBlank()) {
            where.append(" AND s.subject_type = ?");
            args.add(type);
        }
        String pattern = Sql.containsPattern(keyword);
        if (pattern != null) {
            if (includeIdNumber) {
                where.append(" AND lower(s.name || ' ' || coalesce(s.id_number, '')) LIKE ? ESCAPE '\\'");
            } else {
                where.append(" AND lower(s.name) LIKE ? ESCAPE '\\'");
            }
            args.add(pattern);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM subjects s" + where, Long.class, args.toArray());
        long totalElements = total == null ? 0 : total;

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((long) page * size);
        List<SubjectListItem> items = jdbc.query(
                "SELECT s.id, s.subject_type, s.name, s.birth_date, " + CASE_COUNT + " AS case_count FROM subjects s"
                        + where + " ORDER BY s.id LIMIT ? OFFSET ?",
                (rs, i) -> new SubjectListItem(rs.getLong("id"), rs.getString("subject_type"), rs.getString("name"),
                        rs.getObject("birth_date", LocalDate.class), rs.getInt("case_count")),
                pageArgs.toArray());
        return new PageResult<>(items, page, size, totalElements, (int) ((totalElements + size - 1) / size));
    }

    @Override
    public Optional<SubjectRow> findById(Long id) {
        List<SubjectRow> rows = jdbc.query(
                "SELECT id, subject_type, name, birth_date, id_number, address, note FROM subjects "
                        + "WHERE id = ? AND deleted_at IS NULL", ROW, id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public boolean existsOtherWithIdNumber(String idNumber, Long excludeId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM subjects WHERE deleted_at IS NULL AND id_number = ? AND id <> ?",
                Integer.class, idNumber, excludeId == null ? -1L : excludeId);
        return n != null && n > 0;
    }

    @Override
    public Long insert(SubjectRow r, Instant now) {
        KeyHolder keys = new GeneratedKeyHolder();
        OffsetDateTime at = now.atOffset(ZoneOffset.UTC);
        jdbc.update(con -> {
            var ps = con.prepareStatement(
                    "INSERT INTO subjects (subject_type, name, birth_date, id_number, address, note, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", new String[] {"id"});
            ps.setString(1, r.type());
            ps.setString(2, r.name());
            ps.setObject(3, r.birth() == null ? null : Date.valueOf(r.birth()));
            ps.setString(4, r.idn());
            ps.setString(5, r.addr());
            ps.setString(6, r.note());
            ps.setObject(7, at);
            ps.setObject(8, at);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    @Override
    public void update(Long id, SubjectRow r, Instant now) {
        jdbc.update("UPDATE subjects SET subject_type = ?, name = ?, birth_date = ?, id_number = ?, address = ?, "
                        + "note = ?, updated_at = ? WHERE id = ?",
                r.type(), r.name(), r.birth() == null ? null : Date.valueOf(r.birth()), r.idn(), r.addr(), r.note(),
                now.atOffset(ZoneOffset.UTC), id);
    }

    @Override
    public List<CaseLink> casesOf(Long subjectId) {
        return jdbc.query("""
                SELECT c.id, c.case_code, c.title, cs.relation
                FROM case_subjects cs JOIN case_files c ON c.id = cs.case_file_id AND c.deleted_at IS NULL
                WHERE cs.subject_id = ? ORDER BY c.case_code
                """,
                (rs, i) -> new CaseLink(rs.getLong("id"), rs.getString("case_code"), rs.getString("title"),
                        RecordLabels.CASE_RELATION.get(rs.getString("relation")), rs.getString("relation")),
                subjectId);
    }

    @Override
    public List<VehicleLink> vehiclesOf(Long subjectId) {
        return jdbc.query("""
                SELECT v.id, v.plate, v.vehicle_type, sv.relation
                FROM subject_vehicles sv JOIN vehicles v ON v.id = sv.vehicle_id AND v.deleted_at IS NULL
                WHERE sv.subject_id = ? ORDER BY v.id
                """,
                (rs, i) -> new VehicleLink(rs.getLong("id"), rs.getString("plate"), rs.getString("vehicle_type"),
                        RecordLabels.OWNERSHIP.get(rs.getString("relation")), rs.getString("relation")),
                subjectId);
    }
}
