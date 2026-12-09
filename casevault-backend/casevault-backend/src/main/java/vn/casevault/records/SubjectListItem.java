package vn.casevault.records;

import java.time.LocalDate;

/** Dong danh sach Doi tuong: ten, loai, ngay sinh hoac thanh lap, so vu viec. Khong chua truong nhay cam. */
public record SubjectListItem(Long id, String type, String name, LocalDate birth, int caseCount) {
}
