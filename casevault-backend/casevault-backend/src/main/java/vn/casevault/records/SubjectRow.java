package vn.casevault.records;

import java.time.LocalDate;

/** Ban ghi doi tuong day du (gia tri that, chua che). */
public record SubjectRow(Long id, String type, String name, LocalDate birth, String idn, String addr, String note) {
}
