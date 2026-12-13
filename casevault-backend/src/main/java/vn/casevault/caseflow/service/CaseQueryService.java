package vn.casevault.caseflow.service;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.repo.CaseQueryStore;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/** Man hinh Vu viec: danh sach, thong ke, chi tiet, lich su. Can CASE_READ; thieu quyen thi 403 va ghi nhat ky DENIED. */
@Service
@Transactional(readOnly = true)
public class CaseQueryService {

    private static final String OBJECT = "CaseFile";

    private final CaseQueryStore store;
    private final AccessGuard guard;

    public CaseQueryService(CaseQueryStore store, AccessGuard guard) {
        this.store = store;
        this.guard = guard;
    }

    public PageResult<CaseListItem> list(String keyword, String status, int page, int size, Actor actor) {
        requireRead(actor, null);
        PageResult.requireValid(page, size);
        return store.search(keyword, status, page, size);
    }

    public CaseDetail get(Long id, Actor actor) {
        requireRead(actor, id);
        return store.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
    }

    public CaseStats stats(Actor actor) {
        requireRead(actor, null);
        return store.stats();
    }

    public List<CaseHistoryItem> history(Long id, Actor actor) {
        requireRead(actor, id);
        store.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
        return store.history(id);
    }

    public CaseMeta meta(Actor actor) {
        requireRead(actor, null);
        return new CaseMeta(store.statusNames(), store.categoryNames());
    }

    private void requireRead(Actor actor, Long caseId) {
        guard.require(actor, PermissionCodes.CASE_READ, AuditActions.VIEW_CASES, OBJECT, caseId);
    }
}
