package vn.casevault.api;

import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.audit.AuditLogFilter;
import vn.casevault.audit.AuditLogItem;
import vn.casevault.audit.AuditLogQueryService;
import vn.casevault.common.PageResult;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;

/** SCRUM-429: xem va loc nhat ky truy cap (landing: "Admin xem va loc nhat ky truy cap"). Chi co GET. */
@RestController
@RequestMapping("/api/admin/audit-logs")
public class AuditLogApiController {

    private final AuditLogQueryService queries;
    private final ActorResolver actors;

    public AuditLogApiController(AuditLogQueryService queries, ActorResolver actors) {
        this.queries = queries;
        this.actors = actors;
    }

    @GetMapping
    public PageResult<AuditLogItem> list(@RequestParam(required = false) Long userId,
                                         @RequestParam(required = false) String username,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String result,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                                         @AuthenticationPrincipal AppUserDetails user) {
        return queries.search(new AuditLogFilter(userId, username, from, to, action, result), page, size,
                actors.actor(user));
    }
}
