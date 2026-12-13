package vn.casevault.records;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/** Man hinh Phuong tien; so khung va so may la truong nhay cam. Trung bien so thi canh bao nhu doi tuong. */
@Service
public class VehicleService {

    static final int PLATE_MAX = 20;
    static final int BRAND_MAX = 50;
    static final int COLOR_MAX = 30;
    static final int NUMBER_MAX = 50;
    static final int NOTE_MAX = 2000;
    private static final String OBJECT = "Vehicle";

    private final VehicleStore store;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public VehicleService(VehicleStore store, AccessGuard guard, AccessAuditLogger audit, Clock clock) {
        this.store = store;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<VehicleListItem> list(String keyword, String vtype, int page, int size, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_READ, AuditActions.VIEW_VEHICLES, OBJECT, null);
        PageResult.requireValid(page, size);
        return store.search(keyword, vtype, page, size);
    }

    @Transactional(readOnly = true)
    public VehicleDetail get(Long id, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_READ, AuditActions.VIEW_VEHICLES, OBJECT, id);
        VehicleRow r = store.findById(id).orElseThrow(VehicleService::notFound);
        boolean sensitive = actor.has(PermissionCodes.SENSITIVE_READ);
        return new VehicleDetail(r.id(), r.vtype(), r.plate(), r.brand(), r.color(),
                RecordLabels.mask(r.chassis(), sensitive), RecordLabels.mask(r.engine(), sensitive), r.note(),
                store.casesOf(id), store.subjectsOf(id));
    }

    @Transactional
    public Long create(VehicleInput in, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.CREATE_VEHICLE, OBJECT, null);
        VehicleRow row = validate(in, null);
        checkDuplicate(row.plate(), null, in.confirmDuplicate());
        Long id = store.insert(row, Instant.now(clock));
        audit.record(actor.userId(), AuditActions.CREATE_VEHICLE, OBJECT, id, AccessAuditLogger.SUCCESS);
        return id;
    }

    @Transactional
    public void update(Long id, VehicleInput in, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.UPDATE_VEHICLE, OBJECT, id);
        VehicleRow existing = store.findById(id).orElseThrow(VehicleService::notFound);
        VehicleRow row = validate(in, existing);
        checkDuplicate(row.plate(), id, in.confirmDuplicate());
        store.update(id, row, Instant.now(clock));
        audit.record(actor.userId(), AuditActions.UPDATE_VEHICLE, OBJECT, id, AccessAuditLogger.SUCCESS);
    }

    // ------------------------------------------------------------------

    private VehicleRow validate(VehicleInput in, VehicleRow existing) {
        String vtype = trimToNull(in.vtype());
        String plate = trimToNull(in.plate());
        String brand = trimToNull(in.brand());
        String color = trimToNull(in.color());
        String chassis = keepIfMasked(trimToNull(in.chassis()), existing == null ? null : existing.chassis(), existing != null);
        String engine = keepIfMasked(trimToNull(in.engine()), existing == null ? null : existing.engine(), existing != null);
        String note = trimToNull(in.note());
        if (vtype == null || !RecordLabels.VEHICLE_TYPES.contains(vtype)
                || (plate != null && plate.length() > PLATE_MAX)
                || (brand != null && brand.length() > BRAND_MAX)
                || (color != null && color.length() > COLOR_MAX)
                || (chassis != null && chassis.length() > NUMBER_MAX)
                || (engine != null && engine.length() > NUMBER_MAX)
                || (note != null && note.length() > NOTE_MAX)
                || RecordLabels.MASK.equals(chassis) || RecordLabels.MASK.equals(engine)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        return new VehicleRow(existing == null ? null : existing.id(), vtype, plate, brand, color, chassis, engine, note);
    }

    private void checkDuplicate(String plate, Long excludeId, boolean confirmed) {
        if (plate != null && !confirmed && store.existsOtherWithPlate(plate, excludeId)) {
            throw new BusinessException(HttpStatus.CONFLICT, MessageCode.MSG_X09);
        }
    }

    private static String keepIfMasked(String value, String current, boolean canKeep) {
        return (canKeep && RecordLabels.MASK.equals(value)) ? current : value;
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
    }

    private static String trimToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}
