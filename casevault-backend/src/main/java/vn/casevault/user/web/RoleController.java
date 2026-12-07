package vn.casevault.user.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.RoleQueryService;

/** SCRUM-427: GET /admin/roles (openapi: roleList, SCR-09). Chi xem; sua vai tro (FR-AUTH-09) la muc Nen co, chua lam. */
@Controller
@RequestMapping("/admin/roles")
public class RoleController {

    private final RoleQueryService roles;

    public RoleController(RoleQueryService roles) {
        this.roles = roles;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("view", roles.listRolesWithPermissions(user.toActor()));
        return "admin/roles/list";
    }
}
