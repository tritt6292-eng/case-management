package vn.casevault.records;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import vn.casevault.common.PageResult;

/** Kho doi tuong. Khong co thao tac xoa (frontend khong co chuc nang xoa). */
public interface SubjectStore {

    /** keyword tim theo ten, va theo giay to dinh danh khi includeIdNumber (chi cho nguoi duoc xem truong nhay cam). */
    PageResult<SubjectListItem> search(String keyword, boolean includeIdNumber, String type, int page, int size);

    Optional<SubjectRow> findById(Long id);

    boolean existsOtherWithIdNumber(String idNumber, Long excludeId);

    Long insert(SubjectRow row, Instant now);

    void update(Long id, SubjectRow row, Instant now);

    List<CaseLink> casesOf(Long subjectId);

    List<VehicleLink> vehiclesOf(Long subjectId);
}
