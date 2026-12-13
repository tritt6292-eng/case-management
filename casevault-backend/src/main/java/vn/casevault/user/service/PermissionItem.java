package vn.casevault.user.service;

/** Mot quyen cua vai tro (openapi: PermissionItem). ownOnly = ky hieu ◐ cua ma tran muc 7. */
public record PermissionItem(Long id, String code, String description, boolean ownOnly) {
}
