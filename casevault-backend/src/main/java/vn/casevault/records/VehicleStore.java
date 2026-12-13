package vn.casevault.records;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import vn.casevault.common.PageResult;

/** Kho phuong tien. Khong co thao tac xoa. */
public interface VehicleStore {

    /** keyword tim theo bien so va loai. */
    PageResult<VehicleListItem> search(String keyword, String vtype, int page, int size);

    Optional<VehicleRow> findById(Long id);

    boolean existsOtherWithPlate(String plate, Long excludeId);

    Long insert(VehicleRow row, Instant now);

    void update(Long id, VehicleRow row, Instant now);

    List<CaseLink> casesOf(Long vehicleId);

    List<SubjectLink> subjectsOf(Long vehicleId);
}
