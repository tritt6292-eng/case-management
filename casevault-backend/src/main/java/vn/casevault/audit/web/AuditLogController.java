package vn.casevault.audit.web;

import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.casevault.audit.AuditLogFilter;
import vn.casevault.audit.AuditLogQueryService;
import vn.casevault.common.PageResult;
import vn.casevault.security.AppUserDetails;

/**
 * SCRUM-429: GET /admin/audit-logs (openapi: auditLogList, SCR-10). Chi co GET: khong co route
 * sua hoac xoa nhat ky (FR-AUDIT-04). Template admin/audit-logs do nhom frontend lam; mo hinh la
 * thuoc tinh "view" kieu PageResult&lt;AuditLogItem&gt;.
 */
@Controller
@RequestMapping("/admin/audit-logs")
public class AuditLogController {

    private final AuditLogQueryService queries;

    public AuditLogController(AuditLogQueryService queries) {
        this.queries = queries;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long userId,
                       @RequestParam(required = false) String username,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                       @RequestParam(required = false) String action,
                       @RequestParam(required = false) String result,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "" + PageResult.DEFAULT_SIZE) int size,
                       @AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("view", queries.search(
                new AuditLogFilter(userId, username, from, to, action, result), page, size, user.toActor()));
        return "admin/audit-logs";
    }
}
