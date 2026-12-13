package vn.casevault.caseflow.service;

import java.time.LocalDate;

/** Du lieu sua ho so (FR-CASE-01). Ma vu viec, trang thai, nguoi phu trach khong sua o day. */
public record CaseUpdateCommand(String title, Long caseTypeId, String description,
                                LocalDate receivedDate, String priority) {
}
