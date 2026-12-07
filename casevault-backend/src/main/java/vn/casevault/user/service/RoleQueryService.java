package vn.casevault.user.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AuditActions;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;
import vn.casevault.user.repo.RoleQueryRepository;

/** SCRUM-427: Admin xem danh sach vai tro va quyen tung vai tro (FR-AUTH-08). Nguoi khac: 403 + nhat ky DENIED. */
@Service
public class RoleQueryService {

    private final RoleQueryRepository roles;
    private final AccessGuard guard;

    public RoleQueryService(RoleQueryRepository roles, AccessGuard guard) {
        this.roles = roles;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<RoleItem> listRolesWithPermissions(Actor actor) {
        guard.require(actor, PermissionCodes.ROLE_VIEW, AuditActions.VIEW_ROLES, "Role", null);
        return roles.findAllWithPermissions();
    }
}
