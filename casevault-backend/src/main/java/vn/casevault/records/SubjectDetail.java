package vn.casevault.records;

import java.time.LocalDate;
import java.util.List;

/** Chi tiet doi tuong; idn va addr bi che neu nguoi xem khong co quyen xem truong nhay cam. */
public record SubjectDetail(Long id, String type, String name, LocalDate birth, String idn, String addr, String note,
                            List<CaseLink> cases, List<VehicleLink> vehicles) {
}
