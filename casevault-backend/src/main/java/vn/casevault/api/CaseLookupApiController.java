package vn.casevault.api;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.caseflow.service.AssigneeOption;
import vn.casevault.caseflow.service.CaseLookupService;
import vn.casevault.caseflow.service.TransitionOption;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/**
 * Du lieu tra cuu cho giao dien ho so:
 *  GET /api/cases/{id}/transitions  cac hanh dong chuyen trang thai duoc phep (kem toStatusId de goi POST)
 *  GET /api/cases/assignees         tai khoan co the giao phu trach
 */
@RestController
@RequestMapping("/api/cases")
public class CaseLookupApiController {

    private final CaseLookupService lookup;
    private final ActorResolver actors;

    public CaseLookupApiController(CaseLookupService lookup, ActorResolver actors) {
        this.lookup = lookup;
        this.actors = actors;
    }

    @GetMapping("/{id}/transitions")
    public List<TransitionOption> transitions(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return lookup.transitionOptions(id, actors.actor(user));
    }

    @GetMapping("/assignees")
    public List<AssigneeOption> assignees(@AuthenticationPrincipal AppUserDetails user) {
        return lookup.assigneeOptions(actors.actor(user));
    }
}
