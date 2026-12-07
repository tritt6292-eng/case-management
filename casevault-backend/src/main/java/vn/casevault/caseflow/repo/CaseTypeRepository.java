package vn.casevault.caseflow.repo;

import java.util.Optional;
import org.springframework.data.repository.Repository;
import vn.casevault.caseflow.domain.CaseType;

public interface CaseTypeRepository extends Repository<CaseType, Long> {

    Optional<CaseType> findById(Long id);
}
