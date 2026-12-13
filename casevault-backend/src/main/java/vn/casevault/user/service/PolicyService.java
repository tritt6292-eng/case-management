package vn.casevault.user.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AccessGuard;
import vn.casevault.security.Actor;
import vn.casevault.security.PermissionCodes;
import vn.casevault.user.repo.RolePermissionStore;

/**
 * Man hinh "Vai tro va quyen" cua frontend: xem va luu 7 nhom quyen cho tung vai tro (FR-AUTH-08, FR-AUTH-09).
 * Xem can ROLE_VIEW, luu can ROLE_MANAGE. Khong cho luu neu sau khi luu chinh nguoi thao tac mat quyen
 * thay doi vai tro (tu khoa minh ra ngoai).
 */
@Service
public class PolicyService {

    private static final String OBJECT = "Role";

    private final RolePermissionStore store;
    private final AccessGuard guard;
    private final AccessAuditLogger audit;

    public PolicyService(RolePermissionStore store, AccessGuard guard, AccessAuditLogger audit) {
        this.store = store;
        this.guard = guard;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<RolePolicy> list(Actor actor) {
        guard.require(actor, PermissionCodes.ROLE_VIEW, AuditActions.VIEW_ROLES, OBJECT, null);
        List<RolePolicy> result = new ArrayList<>();
        store.permissionCodesByRoleName().forEach((role, codes) ->
                result.add(new RolePolicy(role, PolicyKeys.resolve(codes))));
        return result;
    }

    /** policies: ten vai tro -> (ten nhom quyen -> bat/tat). Nhom khong gui len thi giu nguyen. */
    @Transactional
    public void save(Map<String, Map<String, Boolean>> policies, Actor actor) {
        guard.require(actor, PermissionCodes.ROLE_MANAGE, AuditActions.ROLE_PERMISSIONS_CHANGE, OBJECT, null);
        if (policies == null || policies.isEmpty()) {
            throw badRequest();
        }
        Set<String> knownRoles = store.permissionCodesByRoleName().keySet();

        // Kiem tra toan bo truoc khi ghi
        for (Map.Entry<String, Map<String, Boolean>> role : policies.entrySet()) {
            if (!knownRoles.contains(role.getKey()) || role.getValue() == null) {
                throw badRequest();
            }
            for (Map.Entry<String, Boolean> key : role.getValue().entrySet()) {
                if (PolicyKeys.find(key.getKey()) == null || key.getValue() == null) {
                    throw badRequest();
                }
            }
        }

        for (Map.Entry<String, Map<String, Boolean>> role : policies.entrySet()) {
            for (Map.Entry<String, Boolean> entry : role.getValue().entrySet()) {
                PolicyKeys.Key key = PolicyKeys.find(entry.getKey());
                for (String code : key.codes()) {
                    if (entry.getValue()) {
                        store.grant(role.getKey(), code);
                    } else {
                        store.revoke(role.getKey(), code);
                    }
                }
            }
        }

        // Khong de nguoi thao tac tu mat quyen thay doi vai tro (lock-out): throw se rollback ca giao dich
        Map<String, Set<String>> after = store.permissionCodesByRoleName();
        boolean stillCanManageRoles = store.roleNamesOf(actor.userId()).stream()
                .anyMatch(r -> after.getOrDefault(r, Set.of()).contains(PermissionCodes.ROLE_MANAGE));
        if (!stillCanManageRoles) {
            throw badRequest();
        }

        audit.record(actor.userId(), AuditActions.ROLE_PERMISSIONS_CHANGE, OBJECT, null, AccessAuditLogger.SUCCESS);
    }

    private static BusinessException badRequest() {
        return new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
    }
}
