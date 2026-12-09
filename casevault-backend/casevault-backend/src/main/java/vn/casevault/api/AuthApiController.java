package vn.casevault.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.casevault.audit.AccessAuditLogger;
import vn.casevault.audit.AuditActions;
import vn.casevault.audit.AuditEvent;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;
import vn.casevault.security.ActorResolver;
import vn.casevault.security.AppUserDetails;
import vn.casevault.user.service.PolicyKeys;
import vn.casevault.user.service.RegistrationService;

/**
 * Dang nhap, dang ky, dang xuat, "toi la ai" cho frontend (form Dang nhap/Dang ky trong index.html).
 * Dang nhap bang email + mat khau, phien luu bang cookie. Lan dau goi GET /api/auth/me (401 cung duoc) de nhan
 * cookie XSRF-TOKEN, sau do gui header X-XSRF-TOKEN cho moi POST/PUT/DELETE.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    public record LoginRequest(String email, String password) {
    }

    public record RegisterRequest(String name, String email, String password, String confirm) {
    }

    /** Khop doi tuong phien cua frontend {email, name, role} kem 7 quyen da tinh san de an/hien chuc nang. */
    public record MeView(Long id, String email, String name, String role, Map<String, Boolean> permissions) {
    }

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final RegistrationService registration;
    private final ActorResolver actors;
    private final AccessAuditLogger audit;
    private final ApiSupport support;

    public AuthApiController(AuthenticationManager authenticationManager, SecurityContextRepository contextRepository,
                             RegistrationService registration, ActorResolver actors, AccessAuditLogger audit,
                             ApiSupport support) {
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.registration = registration;
        this.actors = actors;
        this.audit = audit;
        this.support = support;
    }

    @PostMapping("/login")
    public MeView login(@RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String email = body.email() == null ? "" : body.email().trim().toLowerCase();
        String password = body.password();
        if (email.isEmpty() || password == null || password.isEmpty()) {
            throw loginFailed(email);
        }
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        } catch (AuthenticationException ex) {   // sai mat khau, khong co tai khoan hoac bi khoa: cung mot thong bao
            throw loginFailed(email);
        }
        if (request.getSession(false) != null) {
            request.changeSessionId();   // chong session fixation
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);

        AppUserDetails user = (AppUserDetails) auth.getPrincipal();
        audit.record(user.getId(), AuditActions.LOGIN, "User", user.getId(), AccessAuditLogger.SUCCESS);
        return view(user);
    }

    @PostMapping("/register")
    public ResponseEntity<ApiMessage> register(@RequestBody RegisterRequest body) {
        registration.register(body.name(), body.email(), body.password(), body.confirm());
        return ResponseEntity.status(HttpStatus.CREATED).body(support.message(MessageCode.MSG_X03));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public MeView me(@AuthenticationPrincipal AppUserDetails principal) {
        return view(actors.fresh(principal));
    }

    // ------------------------------------------------------------------

    private BusinessException loginFailed(String attempted) {
        audit.record(new AuditEvent(null, attempted, AuditActions.LOGIN, "User", null, AccessAuditLogger.FAILURE, null));
        return new BusinessException(HttpStatus.UNAUTHORIZED, MessageCode.MSG_X08);
    }

    static MeView view(AppUserDetails user) {
        String role = user.getRoleNames().isEmpty() ? "" : String.join(", ", user.getRoleNames());
        return new MeView(user.getId(), user.getEmail(), user.getFullName(), role,
                PolicyKeys.resolve(user.toActor().permissions()));
    }
}
