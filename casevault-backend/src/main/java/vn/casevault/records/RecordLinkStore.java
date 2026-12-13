package vn.casevault.records;

/** Lien ket doi tuong, phuong tien voi vu viec va voi nhau. Cac ham delete tra ve true neu co dong bi xoa. */
public interface RecordLinkStore {

    void upsertCaseSubject(Long caseId, Long subjectId, String relation);

    boolean deleteCaseSubject(Long caseId, Long subjectId);

    void insertCaseVehicle(Long caseId, Long vehicleId);

    boolean deleteCaseVehicle(Long caseId, Long vehicleId);

    void upsertSubjectVehicle(Long subjectId, Long vehicleId, String relation);

    boolean deleteSubjectVehicle(Long subjectId, Long vehicleId);
}
