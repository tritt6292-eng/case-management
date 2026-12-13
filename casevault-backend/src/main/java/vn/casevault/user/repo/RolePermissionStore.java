package vn.casevault.user.repo;

import java.util.Map;
import java.util.Set;

/** Doc va ghi quyen theo ten vai tro cho man hinh "Vai tro va quyen". */
public interface RolePermissionStore {

    /** Ten vai tro (theo ma vai tro tang dan) -> cac ma quyen. Vai tro khong co quyen van xuat hien voi tap rong. */
    Map<String, Set<String>> permissionCodesByRoleName();

    /** Cap quyen (own_only = false); da co thi dat lai own_only = false. */
    void grant(String roleName, String permissionCode);

    void revoke(String roleName, String permissionCode);

    Set<String> roleNamesOf(Long userId);
}
