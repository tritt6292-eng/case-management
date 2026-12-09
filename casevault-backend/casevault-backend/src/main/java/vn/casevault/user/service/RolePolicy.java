package vn.casevault.user.service;

import java.util.Map;

/** Chinh sach cua mot vai tro: ten nhom quyen (casesRead, ...) -> bat/tat. */
public record RolePolicy(String role, Map<String, Boolean> permissions) {
}
