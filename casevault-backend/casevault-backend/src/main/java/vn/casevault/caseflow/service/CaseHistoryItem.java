package vn.casevault.caseflow.service;

import java.time.Instant;

/** Mot dong lich su xu ly: ai lam, luc nao, lam gi (BR-07, BR-09). */
public record CaseHistoryItem(Long id, Instant performedAt, String performedBy, String action, String content,
                              String oldStatus, String newStatus) {
}
