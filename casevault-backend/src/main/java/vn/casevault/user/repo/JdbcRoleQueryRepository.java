package vn.casevault.user.repo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.casevault.user.service.PermissionItem;
import vn.casevault.user.service.RoleItem;

@Repository
public class JdbcRoleQueryRepository implements RoleQueryRepository {

    private final JdbcTemplate jdbc;

    public JdbcRoleQueryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<RoleItem> findAllWithPermissions() {
        Map<Long, RoleItem> roles = new LinkedHashMap<>();
        jdbc.query("""
                SELECT r.id AS role_id, r.name AS role_name, r.description AS role_desc,
                       p.id AS perm_id, p.code AS perm_code, p.description AS perm_desc, rp.own_only
                FROM roles r
                LEFT JOIN role_permissions rp ON rp.role_id = r.id
                LEFT JOIN permissions p ON p.id = rp.permission_id
                ORDER BY r.id, p.code
                """,
                rs -> {
                    long roleId = rs.getLong("role_id");
                    RoleItem role = roles.computeIfAbsent(roleId, id -> {
                        try {
                            return new RoleItem(id, rs.getString("role_name"), rs.getString("role_desc"),
                                    new ArrayList<>());
                        } catch (java.sql.SQLException e) {
                            throw new IllegalStateException(e);
                        }
                    });
                    Long permId = rs.getObject("perm_id", Long.class);
                    if (permId != null) {
                        role.permissions().add(new PermissionItem(permId, rs.getString("perm_code"),
                                rs.getString("perm_desc"), rs.getBoolean("own_only")));
                    }
                });
        return new ArrayList<>(roles.values());
    }
}
