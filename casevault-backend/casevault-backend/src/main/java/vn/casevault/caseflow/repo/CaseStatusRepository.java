package vn.casevault.caseflow.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.casevault.caseflow.domain.CaseStatus;

public interface CaseStatusRepository extends JpaRepository<CaseStatus, Long> {

    Optional<CaseStatus> findByName(String name);
}
