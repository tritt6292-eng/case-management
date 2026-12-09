package vn.casevault.user.repo;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRolePermissionStore implements RolePermissionStore {

    private final JdbcTemplate jdbc;

    public JdbcRolePermissionStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<String, Set<String>> permissionCodesByRoleName() {
        Map<String, Set<String>> result = new LinkedHashMap<>();
        jdbc.query("""
                SELECT r.name AS role_name, p.code AS code
                FROM roles r
                LEFT JOIN role_permissions rp ON rp.role_id = r.id
                LEFT JOIN permissions p ON p.id = rp.permission_id
                ORDER BY r.id, p.code
                """,
                rs -> {
                    Set<String> codes = result.computeIfAbsent(rs.getString("role_name"), k -> new LinkedHashSet<>());
                    String code = rs.getString("code");
                    if (code != null) {
                        codes.add(code);
                    }
                });
        return result;
    }

    @Override
    public void grant(String roleName, String permissionCode) {
        jdbc.update("""
                INSERT INTO role_permissions (role_id, permission_id, own_only)
                SELECT r.id, p.id, FALSE FROM roles r, permissions p WHERE r.name = ? AND p.code = ?
                ON CONFLICT (role_id, permission_id) DO UPDATE SET own_only = FALSE
                """, roleName, permissionCode);
    }

    @Override
    public void revoke(String roleName, String permissionCode) {
        jdbc.update("""
                DELETE FROM role_permissions
                WHERE role_id = (SELECT id FROM roles WHERE name = ?)
                  AND permission_id = (SELECT id FROM permissions WHERE code = ?)
                """, roleName, permissionCode);
    }

    @Override
    public Set<String> roleNamesOf(Long userId) {
        return new LinkedHashSet<>(jdbc.queryForList(
                "SELECT r.name FROM user_roles ur JOIN roles r ON r.id = ur.role_id WHERE ur.user_id = ?",
                String.class, userId));
    }
}
