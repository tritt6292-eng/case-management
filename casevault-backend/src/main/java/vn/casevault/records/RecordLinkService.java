package vn.casevault.records;

import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.caseflow.domain.ProcessingHistory;
import vn.casevault.caseflow.repo.ProcessingHistoryRepository;
import vn.casevault.caseflow.service.CaseLockGuard;
import vn.casevault.caseflow.service.HistoryActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;

/**
 * Gan va go doi tuong, phuong tien vao vu viec va quan he so huu/su dung giua doi tuong va phuong tien.
 * Gan/go vao vu viec di qua CaseLockGuard (ho so da dong: 409 MSG-E12, SCRUM-398) va ghi lich su xu ly.
 * Thu tu: quyen (403) -> ho so (404/409) -> du lieu (400/404).
 */
@Service
public class RecordLinkService {

    private final RecordLinkStore links;
    private final SubjectStore subjects;
    private final VehicleStore vehicles;
    private final CaseLockGuard lockGuard;
    private final ProcessingHistoryRepository history;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;
    private final Clock clock;

    public RecordLinkService(RecordLinkStore links, SubjectStore subjects, VehicleStore vehicles,
                             CaseLockGuard lockGuard, ProcessingHistoryRepository history, AccessGuard guard,
                             AccessAuditLogger audit, Clock clock) {
        this.links = links;
        this.subjects = subjects;
        this.vehicles = vehicles;
        this.lockGuard = lockGuard;
        this.history = history;
        this.guard = guard;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void linkCaseSubject(Long caseId, Long subjectId, String relation, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.LINK_RECORD, "CaseFile", caseId);
        String rel = relation == null || relation.isBlank() ? RecordLabels.DEFAULT_CASE_RELATION : relation.trim();
        if (!RecordLabels.CASE_RELATION.containsKey(rel)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        lockGuard.assertEditable(caseId);
        SubjectRow s = subjects.findById(subjectId).orElseThrow(RecordLinkService::notFound);
        links.upsertCaseSubject(caseId, subjectId, rel);
        record(caseId, HistoryActions.LINK, "Gắn đối tượng: " + s.name() + " (" + RecordLabels.CASE_RELATION.get(rel) + ")",
                AuditActions.LINK_RECORD, actor);
    }

    @Transactional
    public void unlinkCaseSubject(Long caseId, Long subjectId, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.UNLINK_RECORD, "CaseFile", caseId);
        lockGuard.assertEditable(caseId);
        SubjectRow s = subjects.findById(subjectId).orElseThrow(RecordLinkService::notFound);
        if (!links.deleteCaseSubject(caseId, subjectId)) {
            throw notFound();
        }
        record(caseId, HistoryActions.UNLINK, "Gỡ đối tượng: " + s.name(), AuditActions.UNLINK_RECORD, actor);
    }

    @Transactional
    public void linkCaseVehicle(Long caseId, Long vehicleId, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.LINK_RECORD, "CaseFile", caseId);
        lockGuard.assertEditable(caseId);
        VehicleRow v = vehicles.findById(vehicleId).orElseThrow(RecordLinkService::notFound);
        links.insertCaseVehicle(caseId, vehicleId);
        record(caseId, HistoryActions.LINK, "Gắn phương tiện: " + label(v), AuditActions.LINK_RECORD, actor);
    }

    @Transactional
    public void unlinkCaseVehicle(Long caseId, Long vehicleId, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.UNLINK_RECORD, "CaseFile", caseId);
        lockGuard.assertEditable(caseId);
        VehicleRow v = vehicles.findById(vehicleId).orElseThrow(RecordLinkService::notFound);
        if (!links.deleteCaseVehicle(caseId, vehicleId)) {
            throw notFound();
        }
        record(caseId, HistoryActions.UNLINK, "Gỡ phương tiện: " + label(v), AuditActions.UNLINK_RECORD, actor);
    }

    @Transactional
    public void linkSubjectVehicle(Long subjectId, Long vehicleId, String relation, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.LINK_RECORD, "Subject", subjectId);
        String rel = relation == null ? null : relation.trim();
        if (rel == null || !RecordLabels.OWNERSHIP.containsKey(rel)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
        subjects.findById(subjectId).orElseThrow(RecordLinkService::notFound);
        vehicles.findById(vehicleId).orElseThrow(RecordLinkService::notFound);
        links.upsertSubjectVehicle(subjectId, vehicleId, rel);
        audit.record(actor.userId(), AuditActions.LINK_RECORD, "Subject", subjectId, AccessAuditLogger.SUCCESS);
    }

    @Transactional
    public void unlinkSubjectVehicle(Long subjectId, Long vehicleId, Actor actor) {
        guard.require(actor, PermissionCodes.RECORD_WRITE, AuditActions.UNLINK_RECORD, "Subject", subjectId);
        if (!links.deleteSubjectVehicle(subjectId, vehicleId)) {
            throw notFound();
        }
        audit.record(actor.userId(), AuditActions.UNLINK_RECORD, "Subject", subjectId, AccessAuditLogger.SUCCESS);
    }

    // ------------------------------------------------------------------

    private void record(Long caseId, String action, String content, String auditAction, Actor actor) {
        Instant now = Instant.now(clock);
        history.save(new ProcessingHistory(caseId, actor.userId(), now, action, content, null, null));
        audit.record(actor.userId(), auditAction, "CaseFile", caseId, AccessAuditLogger.SUCCESS);
    }

    private static String label(VehicleRow v) {
        return v.plate() != null ? v.plate() : v.vtype();
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, MessageCode.ERR_404);
    }
}
