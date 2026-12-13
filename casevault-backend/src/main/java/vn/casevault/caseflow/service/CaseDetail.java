package vn.casevault.caseflow.service;

import java.time.Instant;
import java.time.LocalDate;

/** Chi tiet ho so: them mo ta va thoi diem cap nhat. assignee la ho ten (hoac null neu chua phan cong). */
public record CaseDetail(Long id, String code, String title, String category, String status, String assignee,
                         LocalDate created, String description, Instant updatedAt) {
}
