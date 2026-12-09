package vn.casevault.records;

/** Dong danh sach Phuong tien: bien so, loai, nhan hieu, mau, so vu viec. */
public record VehicleListItem(Long id, String vtype, String plate, String brand, String color, int caseCount) {
}
