package vn.casevault.caseflow.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.casevault.caseflow.domain.ProcessingHistory;

public interface ProcessingHistoryRepository extends JpaRepository<ProcessingHistory, Long> {

    long countByCaseFileIdAndAction(Long caseFileId, String action);
}
