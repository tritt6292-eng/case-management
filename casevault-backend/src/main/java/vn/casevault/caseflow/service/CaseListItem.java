package vn.casevault.caseflow.service;

import java.time.LocalDate;

/** Mot dong danh sach ho so; ten truong khop doi tuong ho so cua frontend (id, code, title, category, status, assignee, created). */
public record CaseListItem(Long id, String code, String title, String category, String status,
                           String assignee, LocalDate created) {
}
