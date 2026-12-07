package vn.casevault.caseflow.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcUserDirectory implements UserDirectory {

    private final JdbcTemplate jdbc;

    public JdbcUserDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existsActive(Long userId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ? AND status = 'ACTIVE'", Integer.class, userId);
        return n != null && n > 0;
    }
}
