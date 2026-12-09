package vn.casevault.caseflow.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.CaseStatusRepository;
import vn.casevault.caseflow.repo.StatusTransitionRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/**
 * SCRUM-345: kiem tra chuyen trang thai hop le dua tren bang status_transitions (BR-02).
 * Doc tu CSDL nen doi bang chuyen khong can sua ma (FR-CASE-10).
 */
@Service
@Transactional(readOnly = true)
public class StatusTransitionService {

    private final CaseStatusRepository statuses;
    private final StatusTransitionRepository transitions;

    public StatusTransitionService(CaseStatusRepository statuses, StatusTransitionRepository transitions) {
        this.statuses = statuses;
        this.transitions = transitions;
    }

    /** Tra ve dong chuyen hop le, hoac nem 409 MSG-E05 neu cap (tu, sang) khong co trong bang. */
    public StatusTransition requireTransition(CaseStatus from, CaseStatus to) {
        return transitions.findByFromStatus_IdAndToStatus_Id(from.getId(), to.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_E05));
    }

    public boolean isAllowed(CaseStatus from, CaseStatus to) {
        return transitions.findByFromStatus_IdAndToStatus_Id(from.getId(), to.getId()).isPresent();
    }

    /** Trang thai dich do nguoi dung gui len; khong co hoac sai ma thi 400 MSG-E10. */
    public CaseStatus statusById(Long id) {
        if (id == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        return statuses.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10));
    }

    /** Trang thai mac dinh cua he thong; thieu trong CSDL la loi cau hinh (500). */
    public CaseStatus statusByName(String name) {
        return statuses.findByName(name)
                .orElseThrow(() -> new IllegalStateException("Thiếu trạng thái trong case_statuses: " + name));
    }
}
