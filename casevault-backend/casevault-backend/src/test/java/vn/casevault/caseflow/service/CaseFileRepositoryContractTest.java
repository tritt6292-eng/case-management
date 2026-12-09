package vn.casevault.caseflow.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.casevault.caseflow.repo.CaseFileRepository;

/** SCRUM-398: khong co chuc nang xoa cung ho so (FR-CASE-14, BR-06). */
class CaseFileRepositoryContractTest {

    @Test
    void repositoryExposesNoDeleteOrRemoveOperation() {
        for (Method m : CaseFileRepository.class.getMethods()) {
            String name = m.getName().toLowerCase();
            assertFalse(name.startsWith("delete") || name.startsWith("remove"),
                    "CaseFileRepository khong duoc co thao tac xoa: " + m.getName());
        }
    }

    @Test
    void repositoryDoesNotExtendJpaRepositoryWhichWouldExposeDeleteById() {
        assertFalse(JpaRepository.class.isAssignableFrom(CaseFileRepository.class));
        assertTrue(Arrays.stream(CaseFileRepository.class.getMethods())
                .anyMatch(m -> m.getName().equals("findByIdAndDeletedAtIsNull")));
    }
}
