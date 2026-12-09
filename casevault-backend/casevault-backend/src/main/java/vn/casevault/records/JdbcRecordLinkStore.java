package vn.casevault.records;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRecordLinkStore implements RecordLinkStore {

    private final JdbcTemplate jdbc;

    public JdbcRecordLinkStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void upsertCaseSubject(Long caseId, Long subjectId, String relation) {
        jdbc.update("INSERT INTO case_subjects (case_file_id, subject_id, relation) VALUES (?, ?, ?) "
                + "ON CONFLICT (case_file_id, subject_id) DO UPDATE SET relation = EXCLUDED.relation",
                caseId, subjectId, relation);
    }

    @Override
    public boolean deleteCaseSubject(Long caseId, Long subjectId) {
        return jdbc.update("DELETE FROM case_subjects WHERE case_file_id = ? AND subject_id = ?", caseId, subjectId) > 0;
    }

    @Override
    public void insertCaseVehicle(Long caseId, Long vehicleId) {
        jdbc.update("INSERT INTO case_vehicles (case_file_id, vehicle_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                caseId, vehicleId);
    }

    @Override
    public boolean deleteCaseVehicle(Long caseId, Long vehicleId) {
        return jdbc.update("DELETE FROM case_vehicles WHERE case_file_id = ? AND vehicle_id = ?", caseId, vehicleId) > 0;
    }

    @Override
    public void upsertSubjectVehicle(Long subjectId, Long vehicleId, String relation) {
        jdbc.update("INSERT INTO subject_vehicles (subject_id, vehicle_id, relation) VALUES (?, ?, ?) "
                + "ON CONFLICT (subject_id, vehicle_id) DO UPDATE SET relation = EXCLUDED.relation",
                subjectId, vehicleId, relation);
    }

    @Override
    public boolean deleteSubjectVehicle(Long subjectId, Long vehicleId) {
        return jdbc.update("DELETE FROM subject_vehicles WHERE subject_id = ? AND vehicle_id = ?",
                subjectId, vehicleId) > 0;
    }
}
