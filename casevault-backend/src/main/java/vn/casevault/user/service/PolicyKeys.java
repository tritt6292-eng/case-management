package vn.casevault.user.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.casevault.security.PermissionCodes;

/**
 * 7 nhom quyen cua man hinh "Vai tro va quyen" trong frontend (script.js: DEFAULT_POLICY) va cac ma quyen
 * thuc te trong bang permissions. Mot nhom bat/tat dong thoi tat ca ma quyen cua no; nhom duoc coi la "bat"
 * khi vai tro co ma quyen dai dien (indicator).
 *
 * casesWrite gom ca quyen quy trinh (phan cong, xu ly, duyet, mo lai) vi frontend cho phep doi trang thai
 * va nguoi phu trach ngay trong form sua ho so; cung nhom nay con co tai len tai lieu va them ghi chu xu ly (V5).
 */
public final class PolicyKeys {

    public record Key(String name, String indicator, List<String> codes) {
    }

    public static final List<Key> ALL = List.of(
            new Key("casesRead", PermissionCodes.CASE_READ, List.of(PermissionCodes.CASE_READ)),
            new Key("casesWrite", PermissionCodes.CASE_EDIT, List.of(PermissionCodes.CASE_EDIT,
                    PermissionCodes.CASE_ASSIGN, PermissionCodes.CASE_PROCESS, PermissionCodes.CASE_REVIEW,
                    PermissionCodes.CASE_REOPEN, PermissionCodes.ATTACHMENT_UPLOAD, PermissionCodes.CASE_NOTE)),
            new Key("recordsRead", PermissionCodes.RECORD_READ, List.of(PermissionCodes.RECORD_READ)),
            new Key("recordsWrite", PermissionCodes.RECORD_WRITE, List.of(PermissionCodes.RECORD_WRITE)),
            // tai tai lieu xuong di cung quyen xem du lieu nhay cam (nguoi chi doc khong tai xuong, SRS muc 7)
            new Key("sensitiveRead", PermissionCodes.SENSITIVE_READ,
                    List.of(PermissionCodes.SENSITIVE_READ, PermissionCodes.ATTACHMENT_DOWNLOAD)),
            new Key("usersManage", PermissionCodes.USER_MANAGE,
                    List.of(PermissionCodes.USER_MANAGE, PermissionCodes.AUDIT_VIEW)),
            new Key("rolesManage", PermissionCodes.ROLE_MANAGE,
                    List.of(PermissionCodes.ROLE_MANAGE, PermissionCodes.ROLE_VIEW)));

    private PolicyKeys() {
    }

    public static Key find(String name) {
        return ALL.stream().filter(k -> k.name().equals(name)).findFirst().orElse(null);
    }

    /** Tu tap ma quyen sang 7 gia tri true/false theo ten nhom (thu tu nhu frontend). */
    public static Map<String, Boolean> resolve(Set<String> permissionCodes) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (Key key : ALL) {
            result.put(key.name(), permissionCodes.contains(key.indicator()));
        }
        return result;
    }
}
