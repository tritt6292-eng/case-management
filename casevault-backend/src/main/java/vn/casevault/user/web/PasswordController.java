package vn.casevault.user.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.casevault.common.MessageCode;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.PasswordService;

/** SCRUM-428: /account/password (openapi: changePasswordPage, changePassword, SCR-11). Moi vai tro dung duoc. */
@Controller
@RequestMapping("/account/password")
public class PasswordController {

    private final PasswordService passwords;

    public PasswordController(PasswordService passwords) {
        this.passwords = passwords;
    }

    @GetMapping
    public String page() {
        return "account/password";
    }

    @PostMapping
    public String change(ChangePasswordForm form, @AuthenticationPrincipal AppUserDetails user,
                         RedirectAttributes redirect) {
        passwords.changeOwnPassword(user.getId(), form.currentPassword(), form.newPassword(), form.confirmPassword());
        redirect.addFlashAttribute("flashMessage", MessageCode.MSG_S04.key());
        return "redirect:/account/password";
    }
}
