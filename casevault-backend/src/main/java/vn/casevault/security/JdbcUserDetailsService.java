package vn.casevault.security;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Khung dang nhap TOI THIEU de chay duoc SCRUM-325. Khoa tam sau [5] lan sai,
 * thong bao loi chung... thuoc SCRUM-146 (Bao) va se thay the lop nay.
 */
@Service
public class JdbcUserDetailsService implements UserDetailsService {

    private record UserRow(Long id, String username, String passwordHash, String status) {
    }

    private final JdbcTemplate jdbc;

    public JdbcUserDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        List<UserRow> rows = jdbc.query(
                "SELECT id, username, password_hash, status FROM users WHERE username = ?",
                (rs, i) -> new UserRow(rs.getLong("id"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("status")),
                username);
        if (rows.isEmpty()) {
            throw new UsernameNotFoundException("Không tìm thấy tài khoản");
        }
        UserRow u = rows.get(0);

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

        return new AppUserDetails(u.id(), u.username(), u.passwordHash(), "ACTIVE".equals(u.status()), permissions);
    }
}
