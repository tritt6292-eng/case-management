package vn.casevault.records;

/** Ban ghi phuong tien day du (gia tri that, chua che). */
public record VehicleRow(Long id, String vtype, String plate, String brand, String color, String chassis,
                         String engine, String note) {
}
