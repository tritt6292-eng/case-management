package vn.casevault.caseflow.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ma vu viec tu cap VV-<nam>-<so 5 chu so> (BR-01, khong doi sau khi cap). So tang dan lay tu sequence
 * case_code_seq nen khong trung du nhieu nguoi tao cung luc. Nam theo gio Viet Nam.
 */
@Component
public class CaseCodeGenerator {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public CaseCodeGenerator(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public String next() {
        Long n = jdbc.queryForObject("SELECT nextval('case_code_seq')", Long.class);
        int year = LocalDate.now(clock.withZone(VN)).getYear();
        return String.format("VV-%04d-%05d", year, n);
    }
}
