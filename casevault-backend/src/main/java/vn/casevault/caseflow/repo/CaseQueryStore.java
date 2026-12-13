package vn.casevault.caseflow.repo;

import java.util.List;
import java.util.Optional;
import vn.casevault.caseflow.service.CaseDetail;
import vn.casevault.caseflow.service.CaseHistoryItem;
import vn.casevault.caseflow.service.CaseListItem;
import vn.casevault.caseflow.service.CaseStats;
import vn.casevault.common.PageResult;

/** Truy van chi doc cho man hinh Vu viec. Ho so da xoa mem khong bao gio xuat hien. */
public interface CaseQueryStore {

    /** keyword: tim theo ma, tieu de, nguoi phu trach; status: ten trang thai; null = khong loc. page tu 0. */
    PageResult<CaseListItem> search(String keyword, String status, int page, int size);

    Optional<CaseDetail> findById(Long id);

    CaseStats stats();

    List<CaseHistoryItem> history(Long caseId);

    List<String> statusNames();

    List<String> categoryNames();
}
