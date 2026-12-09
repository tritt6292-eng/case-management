package vn.casevault.api;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.common.MessageCode;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.PolicyService;
import vn.casevault.user.service.RolePolicy;

/**
 * Man hinh "Vai tro va quyen". PUT nhan dung dang frontend luu: {"Quản lý": {casesRead: true, ...}, "Người xem": {...}}.
 */
@RestController
@RequestMapping("/api/admin/roles")
public class RoleApiController {

    private final PolicyService policies;
    private final ActorResolver actors;
    private final ApiSupport support;

    public RoleApiController(PolicyService policies, ActorResolver actors, ApiSupport support) {
        this.policies = policies;
        this.actors = actors;
        this.support = support;
    }

    @GetMapping
    public List<RolePolicy> list(@AuthenticationPrincipal AppUserDetails user) {
        return policies.list(actors.actor(user));
    }

    @PutMapping
    public ApiMessage save(@RequestBody Map<String, Map<String, Boolean>> body,
                           @AuthenticationPrincipal AppUserDetails user) {
        policies.save(body, actors.actor(user));
        return support.message(MessageCode.MSG_X07);
    }
}
