package vn.casevault.caseflow.repo;

import java.util.List;
import java.util.Optional;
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

    @Override
    public Optional<Long> findActiveIdByFullName(String fullName) {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM users WHERE status = 'ACTIVE' AND lower(full_name) = lower(?) ORDER BY id LIMIT 1",
                Long.class, fullName);
        return ids.isEmpty() ? Optional.empty() : Optional.of(ids.get(0));
    }

    @Override
    public Optional<String> findFullName(Long userId) {
        List<String> names = jdbc.queryForList("SELECT full_name FROM users WHERE id = ?", String.class, userId);
        return names.isEmpty() ? Optional.empty() : Optional.of(names.get(0));
    }
}
