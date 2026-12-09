package vn.casevault.api;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.UserAdminService;

/**
 * Man hinh "Nguoi dung": danh sach tai khoan (name, email, role, active), doi vai tro, khoa/mo khoa.
 * Tai khoan moi tao bang man hinh Dang ky nen khong co POST o day. Khong co route xoa (BR-10).
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserApiController {

    /** Khop dong tai khoan cua frontend: {name, email, role, active}. */
    public record UserView(Long id, String name, String email, String role, boolean active) {
    }

    public record RoleRequest(String role) {
    }

    private final UserAdminService users;
    private final ActorResolver actors;
    private final ApiSupport support;

    public UserApiController(UserAdminService users, ActorResolver actors, ApiSupport support) {
        this.users = users;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping
    public PageResult<UserView> list(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "" + PageResult.MAX_SIZE) int size,
                                     @AuthenticationPrincipal AppUserDetails user) {
        PageResult<vn.casevault.user.service.UserItem> result = users.list(page, size, actors.actor(user));
        List<UserView> items = result.items().stream()
                .map(u -> new UserView(u.id(), u.fullName(), u.email(), String.join(", ", u.roles()),
                        "ACTIVE".equals(u.status())))
                .toList();
        return new PageResult<>(items, result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    @PutMapping("/{id}/role")
    public ApiMessage changeRole(@PathVariable Long id, @RequestBody RoleRequest body,
                                 @AuthenticationPrincipal AppUserDetails user) {
        users.changeRole(id, body.role(), actors.actor(user));
        return support.message(MessageCode.MSG_X04);
    }

    @PostMapping("/{id}/lock")
    public ApiMessage lock(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        users.lock(id, actors.actor(user));
        return support.message(MessageCode.MSG_X05);
    }

    @PostMapping("/{id}/unlock")
    public ApiMessage unlock(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        users.unlock(id, actors.actor(user));
        return support.message(MessageCode.MSG_X06);
    }
}
