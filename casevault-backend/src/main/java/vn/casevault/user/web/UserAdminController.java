package vn.casevault.user.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.casevault.common.MessageCode;
import vn.casevault.common.PageResult;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.UserAdminService;
import vn.casevault.user.service.UserCreateCommand;
import vn.casevault.user.service.UserUpdateCommand;

/**
 * SCRUM-405: quan ly nguoi dung (openapi: AUTH-USER, SCR-08). Chi Admin, kiem tra o UserAdminService.
 * Khong co route xoa tai khoan (BR-10). Cac trang bieu mau GET /new va /{id}/edit do nhom frontend lam
 * (can danh sach vai tro cho o chon); template admin/users/list nhan thuoc tinh "view" kieu PageResult.
 */
@Controller
@RequestMapping("/admin/users")
public class UserAdminController {

    private static final String LIST = "redirect:/admin/users";

    private final UserAdminService users;

    public UserAdminController(UserAdminService users) {
        this.users = users;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                       @AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("view", users.list(page, size, user.toActor()));
        return "admin/users/list";
    }

    @PostMapping
    public String create(UserCreateForm form, @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        users.create(new UserCreateCommand(form.username(), form.fullName(), form.email(),
                form.password(), form.roleIds()), user.toActor());
        return saved(redirect);
    }

    @PostMapping("/{userId}")
    public String update(@PathVariable Long userId, UserUpdateForm form,
                         @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        users.update(userId, new UserUpdateCommand(form.fullName(), form.email(), form.roleIds()), user.toActor());
        return saved(redirect);
    }

    @PostMapping("/{userId}/lock")
    public String lock(@PathVariable Long userId, @AuthenticationPrincipal AppUserDetails user,
                       RedirectAttributes redirect) {
        users.lock(userId, user.toActor());
        return saved(redirect);
    }

    @PostMapping("/{userId}/unlock")
    public String unlock(@PathVariable Long userId, @AuthenticationPrincipal AppUserDetails user,
                         RedirectAttributes redirect) {
        users.unlock(userId, user.toActor());
        return saved(redirect);
    }

    private static String saved(RedirectAttributes redirect) {
        redirect.addFlashAttribute("flashMessage", MessageCode.MSG_S04.key());
        return LIST;
    }
}
