package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static vn.casevault.caseflow.service.WorkflowFixtures.*;

import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.casevault.caseflow.domain.CaseStatus;
import vn.casevault.caseflow.domain.StatusTransition;
import vn.casevault.caseflow.repo.CaseStatusRepository;
import vn.casevault.caseflow.repo.StatusTransitionRepository;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** SCRUM-345/347: service kiem tra chuyen hop le (BR-02). */
@ExtendWith(MockitoExtension.class)
class StatusTransitionServiceTest {

    @Mock CaseStatusRepository statuses;
    @Mock StatusTransitionRepository transitionRepo;

    StatusTransitionService service;

    @BeforeEach
    void setUp() {
        for (CaseStatus s : STATUSES) {
            lenient().when(statuses.findById(s.getId())).thenReturn(Optional.of(s));
            lenient().when(statuses.findByName(s.getName())).thenReturn(Optional.of(s));
        }
        for (StatusTransition t : TRANSITIONS) {
            lenient().when(transitionRepo.findByFromStatus_IdAndToStatus_Id(
                    t.getFromStatus().getId(), t.getToStatus().getId())).thenReturn(Optional.of(t));
        }
        service = new StatusTransitionService(statuses, transitionRepo);
    }

    static Stream<Arguments> validPairs() {
        return TRANSITIONS.stream().map(t -> Arguments.of(t.getFromStatus(), t.getToStatus(), t));
    }

    static Stream<Arguments> invalidPairs() {
        return Stream.of(
                Arguments.of(NEW, IN_PROGRESS),
                Arguments.of(NEW, APPROVED),
                Arguments.of(ASSIGNED, PENDING),
                Arguments.of(IN_PROGRESS, APPROVED),
                Arguments.of(APPROVED, IN_PROGRESS),
                Arguments.of(CLOSED, APPROVED));
    }

    @ParameterizedTest(name = "{0} -> {1} hop le")
    @MethodSource("validPairs")
    void sevenValidTransitionsAreAccepted(CaseStatus from, CaseStatus to, StatusTransition expected) {
        assertSame(expected, service.requireTransition(from, to));
        assertTrue(service.isAllowed(from, to));
    }

    @ParameterizedTest(name = "{0} -> {1} khong hop le")
    @MethodSource("invalidPairs")
    void invalidTransitionIsRejectedWithMsgE05(CaseStatus from, CaseStatus to) {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.requireTransition(from, to));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals(MessageCode.MSG_E05, ex.getCode());
        assertFalse(service.isAllowed(from, to));
    }

    @Test
    void statusByIdRejectsNullAndUnknown() {
        for (Long bad : new Long[] {null, 99L}) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.statusById(bad));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertEquals(MessageCode.MSG_E10, ex.getCode());
        }
    }

    @Test
    void statusByNameFindsSeededStatus() {
        assertSame(CLOSED, service.statusByName(StatusNames.CLOSED));
    }
}
