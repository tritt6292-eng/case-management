package vn.casevault.records;

import java.time.Instant;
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
public class JdbcVehicleStore implements VehicleStore {

    private static final String CASE_COUNT = "(SELECT COUNT(*) FROM case_vehicles cv "
            + "JOIN case_files c ON c.id = cv.case_file_id AND c.deleted_at IS NULL WHERE cv.vehicle_id = v.id)";

    private static final RowMapper<VehicleRow> ROW = (rs, i) -> new VehicleRow(
            rs.getLong("id"), rs.getString("vehicle_type"), rs.getString("plate"), rs.getString("brand"),
            rs.getString("color"), rs.getString("chassis_number"), rs.getString("engine_number"), rs.getString("note"));

    private final JdbcTemplate jdbc;

    public JdbcVehicleStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<VehicleListItem> search(String keyword, String vtype, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE v.deleted_at IS NULL");
        List<Object> args = new ArrayList<>();
        if (vtype != null && !vtype.isBlank()) {
            where.append(" AND v.vehicle_type = ?");
            args.add(vtype);
        }
        String pattern = Sql.containsPattern(keyword);
        if (pattern != null) {
            where.append(" AND lower(coalesce(v.plate, '') || ' ' || v.vehicle_type) LIKE ? ESCAPE '\\'");
            args.add(pattern);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM vehicles v" + where, Long.class, args.toArray());
        long totalElements = total == null ? 0 : total;

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((long) page * size);
        List<VehicleListItem> items = jdbc.query(
                "SELECT v.id, v.vehicle_type, v.plate, v.brand, v.color, " + CASE_COUNT + " AS case_count FROM vehicles v"
                        + where + " ORDER BY v.id LIMIT ? OFFSET ?",
                (rs, i) -> new VehicleListItem(rs.getLong("id"), rs.getString("vehicle_type"), rs.getString("plate"),
                        rs.getString("brand"), rs.getString("color"), rs.getInt("case_count")),
                pageArgs.toArray());
        return new PageResult<>(items, page, size, totalElements, (int) ((totalElements + size - 1) / size));
    }

    @Override
    public Optional<VehicleRow> findById(Long id) {
        List<VehicleRow> rows = jdbc.query(
                "SELECT id, vehicle_type, plate, brand, color, chassis_number, engine_number, note FROM vehicles "
                        + "WHERE id = ? AND deleted_at IS NULL", ROW, id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public boolean existsOtherWithPlate(String plate, Long excludeId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM vehicles WHERE deleted_at IS NULL AND plate = ? AND id <> ?",
                Integer.class, plate, excludeId == null ? -1L : excludeId);
        return n != null && n > 0;
    }

    @Override
    public Long insert(VehicleRow r, Instant now) {
        KeyHolder keys = new GeneratedKeyHolder();
        OffsetDateTime at = now.atOffset(ZoneOffset.UTC);
        jdbc.update(con -> {
            var ps = con.prepareStatement(
                    "INSERT INTO vehicles (vehicle_type, plate, brand, color, chassis_number, engine_number, note, "
                            + "created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", new String[] {"id"});
            ps.setString(1, r.vtype());
            ps.setString(2, r.plate());
            ps.setString(3, r.brand());
            ps.setString(4, r.color());
            ps.setString(5, r.chassis());
            ps.setString(6, r.engine());
            ps.setString(7, r.note());
            ps.setObject(8, at);
            ps.setObject(9, at);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    @Override
    public void update(Long id, VehicleRow r, Instant now) {
        jdbc.update("UPDATE vehicles SET vehicle_type = ?, plate = ?, brand = ?, color = ?, chassis_number = ?, "
                        + "engine_number = ?, note = ?, updated_at = ? WHERE id = ?",
                r.vtype(), r.plate(), r.brand(), r.color(), r.chassis(), r.engine(), r.note(),
                now.atOffset(ZoneOffset.UTC), id);
    }

    @Override
    public List<CaseLink> casesOf(Long vehicleId) {
        return jdbc.query("""
                SELECT c.id, c.case_code, c.title
                FROM case_vehicles cv JOIN case_files c ON c.id = cv.case_file_id AND c.deleted_at IS NULL
                WHERE cv.vehicle_id = ? ORDER BY c.case_code
                """,
                (rs, i) -> new CaseLink(rs.getLong("id"), rs.getString("case_code"), rs.getString("title"), null, null),
                vehicleId);
    }

    @Override
    public List<SubjectLink> subjectsOf(Long vehicleId) {
        return jdbc.query("""
                SELECT s.id, s.name, s.subject_type, sv.relation
                FROM subject_vehicles sv JOIN subjects s ON s.id = sv.subject_id AND s.deleted_at IS NULL
                WHERE sv.vehicle_id = ? ORDER BY s.id
                """,
                (rs, i) -> new SubjectLink(rs.getLong("id"), rs.getString("name"), rs.getString("subject_type"),
                        RecordLabels.OWNERSHIP.get(rs.getString("relation")), rs.getString("relation")),
                vehicleId);
    }
}
