package vn.casevault.user.service;

import java.util.List;

/** Vai tro kem cac quyen (openapi: RoleItem). */
public record RoleItem(Long id, String name, String description, List<PermissionItem> permissions) {
}
