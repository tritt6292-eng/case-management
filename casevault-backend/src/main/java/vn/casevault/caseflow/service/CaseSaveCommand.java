package vn.casevault.caseflow.service;

import java.time.LocalDate;

/**
 * Du lieu form tao/sua ho so cua frontend (script.js: CFG.cases): tieu de, loai vu viec (ten), trang thai (ten),
 * nguoi phu trach (ho ten), ngay tiep nhan, mo ta. reason: ly do khi tra ve hoac mo lai (frontend chua co o nhap).
 */
public record CaseSaveCommand(String title, String category, String status, String assignee,
                              LocalDate created, String description, String reason) {
}
