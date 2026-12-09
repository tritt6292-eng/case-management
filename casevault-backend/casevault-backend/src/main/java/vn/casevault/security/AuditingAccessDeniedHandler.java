package vn.casevault.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;

/** Truy cap bi tu choi o tang bo loc (vi du sai CSRF): ghi nhat ky roi tra 403 (FR-AUDIT-01). */
@Component
public class AuditingAccessDeniedHandler implements AccessDeniedHandler {

    private final AccessAuditLogger audit;

    public AuditingAccessDeniedHandler(AccessAuditLogger audit) {
        this.audit = audit;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = (auth != null && auth.getPrincipal() instanceof AppUserDetails u) ? u.getId() : null;
        audit.record(userId, AuditActions.ACCESS_DENIED, "Request", null, AccessAuditLogger.DENIED);
        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}
