package vn.casevault.caseflow.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/**
 * SCRUM-408: diem chan DUY NHAT cho ho so da dong (BR-05, FR-CASE-12).
 *
 * Moi chuc nang thay doi du lieu gan voi ho so PHAI goi assertEditable() truoc khi ghi:
 * sua ho so, tai len/xoa tai lieu, gan/go doi tuong, gan/go phuong tien, them ghi chu xu ly.
 * Dung cot case_statuses.is_closed, khong so sanh ten trang thai, nen doi ten trang thai
 * khong lam hong quy tac. Mo lai ho so (Da dong -> Dang xu ly) la chuyen trang thai nen
 * khong di qua guard nay.
 */
@Component
public class CaseLockGuard {

    private final CaseFileRepository cases;

    public CaseLockGuard(CaseFileRepository cases) {
        this.cases = cases;
    }

    /** 409 MSG-E12 neu ho so da dong. */
    public void assertEditable(CaseFile caseFile) {
        if (caseFile.isClosed()) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E12);
        }
    }

    /** Dung cho module khac chi co caseId: 404 neu khong co, 409 MSG-E12 neu da dong. */
    @Transactional(readOnly = true)
    public CaseFile assertEditable(Long caseId) {
        CaseFile c = cases.findByIdAndDeletedAtIsNull(caseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404));
        assertEditable(c);
        return c;
    }
}
