package vn.casevault.caseflow.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.casevault.caseflow.domain.StatusTransition;

public interface StatusTransitionRepository extends JpaRepository<StatusTransition, Long> {

    Optional<StatusTransition> findByFromStatus_IdAndToStatus_Id(Long fromStatusId, Long toStatusId);
}
