package vn.casevault.security;

import java.util.Set;

/**
 * Nguoi thuc hien thao tac va quyen hieu luc (BR-11: hop quyen cac vai tro).
 * ownOnlyPermissions: quyen chi duoc dung voi ho so do minh tao hoac duoc giao (◐).
 */
public record Actor(Long userId, Set<String> permissions, Set<String> ownOnlyPermissions) {

    public boolean has(String permissionCode) {
        return permissions.contains(permissionCode);
    }

    public boolean isOwnOnly(String permissionCode) {
        return ownOnlyPermissions.contains(permissionCode);
    }
}
