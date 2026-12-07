package vn.casevault.caseflow.web;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Bieu mau POST /cases/{caseId} (openapi: CaseForm). Ngay theo ISO yyyy-MM-dd. */
public record CaseForm(String title, Long caseTypeId, String description,
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate receivedDate,
                       String priority) {
}
