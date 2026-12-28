package vn.casevault.caseflow.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.casevault.caseflow.domain.StatusTransition;

public interface StatusTransitionRepository extends JpaRepository<StatusTransition, Long> {

    Optional<StatusTransition> findByFromStatus_IdAndToStatus_Id(Long fromStatusId, Long toStatusId);

    /** Cac dong chuyen di ra tu mot trang thai (de giao dien biet nut hanh dong nao hien). */
    List<StatusTransition> findByFromStatus_Id(Long fromStatusId);
}
