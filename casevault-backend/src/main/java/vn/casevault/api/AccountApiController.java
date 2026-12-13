package vn.casevault.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.common.MessageCode;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.PasswordService;

/** Man hinh "Doi mat khau": ten truong khop form frontend (current, next, confirm). Moi vai tro deu dung duoc. */
@RestController
@RequestMapping("/api/account")
public class AccountApiController {

    public record ChangePasswordRequest(String current, String next, String confirm) {
    }

    private final PasswordService passwords;
    private final ActorResolver actors;
    private final ApiSupport support;

    public AccountApiController(PasswordService passwords, ActorResolver actors, ApiSupport support) {
        this.passwords = passwords;
        this.actors = actors;
        this.support = support;
    }

    @PostMapping("/password")
    public ApiMessage changePassword(@RequestBody ChangePasswordRequest body,
                                     @AuthenticationPrincipal AppUserDetails principal) {
        AppUserDetails user = actors.fresh(principal);
        passwords.changeOwnPassword(user.getId(), body.current(), body.next(), body.confirm());
        return support.message(MessageCode.MSG_X02);
    }
}
