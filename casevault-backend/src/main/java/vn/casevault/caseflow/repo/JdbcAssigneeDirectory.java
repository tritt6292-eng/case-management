package vn.casevault.caseflow.repo;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.casevault.caseflow.service.AssigneeOption;

@Repository
public class JdbcAssigneeDirectory implements AssigneeDirectory {

    private final JdbcTemplate jdbc;

    public JdbcAssigneeDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<AssigneeOption> listActive() {
        return jdbc.query("SELECT id, full_name FROM users WHERE status = 'ACTIVE' ORDER BY full_name, id",
                (rs, i) -> new AssigneeOption(rs.getLong("id"), rs.getString("full_name")));
    }
}
