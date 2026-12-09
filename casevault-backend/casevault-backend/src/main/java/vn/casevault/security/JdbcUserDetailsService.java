package vn.casevault.security;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Khung dang nhap: frontend dang nhap bang EMAIL nen tim theo email truoc, khong co thi theo ten dang nhap.
 * Khoa tam sau [5] lan sai, thong bao loi chung... thuoc SCRUM-146 (Bao) va se thay the lop nay.
 */
@Service
public class JdbcUserDetailsService implements UserDetailsService {

    private record UserRow(Long id, String username, String passwordHash, String fullName, String email,
                           String status) {
    }

    private final JdbcTemplate jdbc;

    public JdbcUserDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        List<UserRow> rows = jdbc.query(
                "SELECT id, username, password_hash, full_name, email, status FROM users "
                        + "WHERE lower(email) = lower(?) OR lower(username) = lower(?) "
                        + "ORDER BY CASE WHEN lower(email) = lower(?) THEN 0 ELSE 1 END LIMIT 1",
                (rs, i) -> mapRow(rs), login, login, login);
        if (rows.isEmpty()) {
            throw new UsernameNotFoundException("Không tìm thấy tài khoản");
        }
        return build(rows.get(0));
    }

    /** Doc lai nguoi dung theo ma (dung moi yeu cau API de quyen, vai tro, khoa tai khoan co hieu luc ngay). */
    public Optional<AppUserDetails> loadById(Long id) {
        List<UserRow> rows = jdbc.query(
                "SELECT id, username, password_hash, full_name, email, status FROM users WHERE id = ?",
                (rs, i) -> mapRow(rs), id);
        return rows.isEmpty() ? Optional.empty() : Optional.of(build(rows.get(0)));
    }

    private static UserRow mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new UserRow(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("full_name"), rs.getString("email"), rs.getString("status"));
    }

    private AppUserDetails build(UserRow u) {
        // BR-11: quyen hieu luc = hop quyen cac vai tro; chi ◐ khi moi vai tro cap quyen do deu ◐
        Map<String, Boolean> permissions = new LinkedHashMap<>();
        jdbc.query("""
                SELECT p.code AS code, BOOL_AND(rp.own_only) AS own_only
                FROM user_roles ur
                JOIN role_permissions rp ON rp.role_id = ur.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE ur.user_id = ?
                GROUP BY p.code
                """,
                rs -> {
                    permissions.put(rs.getString("code"), rs.getBoolean("own_only"));
                },
                u.id());

        List<String> roleNames = jdbc.queryForList(
                "SELECT r.name FROM user_roles ur JOIN roles r ON r.id = ur.role_id WHERE ur.user_id = ? ORDER BY r.name",
                String.class, u.id());

        return new AppUserDetails(u.id(), u.username(), u.passwordHash(), "ACTIVE".equals(u.status()),
                permissions, u.fullName(), u.email(), roleNames);
    }
}
