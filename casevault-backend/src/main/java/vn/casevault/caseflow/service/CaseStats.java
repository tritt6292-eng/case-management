package vn.casevault.caseflow.service;

/** 4 o thong ke tren man hinh Vu viec: Tong ho so, Dang xu ly, Cho duyet, Da dong. */
public record CaseStats(long total, long inProgress, long pendingReview, long closed) {
}
