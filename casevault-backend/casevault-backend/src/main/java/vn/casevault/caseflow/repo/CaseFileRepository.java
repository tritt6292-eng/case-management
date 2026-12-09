package vn.casevault.caseflow.repo;

import java.util.Optional;
import org.springframework.data.repository.Repository;
import vn.casevault.caseflow.domain.CaseFile;

/**
 * Co y KHONG ke thua JpaRepository de khong lo deleteById/deleteAll (FR-CASE-14, BR-06).
 * Chi nhung thao tac duoi day duoc phep; xoa mem lam bang cach dat deleted_at.
 */
public interface CaseFileRepository extends Repository<CaseFile, Long> {

    /** Bo qua ho so da xoa mem. */
    Optional<CaseFile> findByIdAndDeletedAtIsNull(Long id);

    <S extends CaseFile> S save(S entity);
}
