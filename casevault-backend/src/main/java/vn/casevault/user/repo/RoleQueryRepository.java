package vn.casevault.user.repo;

import java.util.List;
import vn.casevault.user.service.RoleItem;

public interface RoleQueryRepository {

    /** Moi vai tro kem cac quyen (ke ca own_only), sap theo ma vai tro roi ma quyen. */
    List<RoleItem> findAllWithPermissions();
}
