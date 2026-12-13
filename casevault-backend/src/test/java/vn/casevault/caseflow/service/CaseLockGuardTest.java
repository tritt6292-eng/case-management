package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static vn.casevault.caseflow.service.WorkflowFixtures.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.casevault.caseflow.domain.CaseFile;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.repo.CaseFileRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** SCRUM-408/347: chan thay doi khi ho so da dong (BR-05, MSG-E12). */
@ExtendWith(MockitoExtension.class)
class CaseLockGuardTest {

    @Mock CaseFileRepository cases;

    CaseLockGuard guard;

    @BeforeEach
    void setUp() {
        guard = new CaseLockGuard(cases);
    }

    private CaseFile caseIn(CaseStatus status) {
        CaseFile c = new CaseFile(1L, "VV-2026-00001", status, 11L, 10L);
        lenient().when(cases.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(c));
        return c;
    }

    @Test
    void closedCaseIsRejectedWithMsgE12() {
        CaseFile c = caseIn(CLOSED);

        BusinessException ex = assertThrows(BusinessException.class, () -> guard.assertEditable(c));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(MessageCode.MSG_E12, ex.getCode());
    }

    @Test
    void everyOpenStatusIsEditable() {
        for (CaseStatus open : new CaseStatus[] {NEW, ASSIGNED, IN_PROGRESS, PENDING, APPROVED}) {
            CaseFile c = caseIn(open);
            assertDoesNotThrow(() -> guard.assertEditable(c), open.getName());
        }
    }

    @Test
    void lockFollowsIsClosedFlagNotTheStatusName() {
        CaseStatus renamedClosed = new CaseStatus(9L, "Lưu trữ", 9, true);
        CaseFile c = caseIn(renamedClosed);

        BusinessException ex = assertThrows(BusinessException.class, () -> guard.assertEditable(c));

        assertEquals(MessageCode.MSG_E12, ex.getCode());
    }

    @Test
    void byCaseId_returnsOpenCase() {
        CaseFile c = caseIn(IN_PROGRESS);

        assertSame(c, guard.assertEditable(1L));
    }

    @Test
    void byCaseId_closedCaseIsRejected() {
        caseIn(CLOSED);

        BusinessException ex = assertThrows(BusinessException.class, () -> guard.assertEditable(1L));

        assertEquals(MessageCode.MSG_E12, ex.getCode());
    }

    @Test
    void byCaseId_missingCaseIs404() {
        lenient().when(cases.findByIdAndDeletedAtIsNull(77L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> guard.assertEditable(77L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals(MessageCode.ERR_404, ex.getCode());
    }
}
