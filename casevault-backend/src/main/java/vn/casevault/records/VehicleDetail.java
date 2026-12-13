package vn.casevault.records;

import java.util.List;

/** Chi tiet phuong tien; chassis va engine bi che neu nguoi xem khong co quyen xem truong nhay cam. */
public record VehicleDetail(Long id, String vtype, String plate, String brand, String color, String chassis,
                            String engine, String note, List<CaseLink> cases, List<SubjectLink> subjects) {
}
