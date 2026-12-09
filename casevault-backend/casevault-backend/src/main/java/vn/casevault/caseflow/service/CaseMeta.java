package vn.casevault.caseflow.service;

import java.util.List;

/** Lua chon cho o chon trang thai va goi y loai vu viec tren form. */
public record CaseMeta(List<String> statuses, List<String> categories) {
}
