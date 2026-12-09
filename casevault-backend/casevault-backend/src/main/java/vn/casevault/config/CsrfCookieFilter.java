package vn.casevault.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Spring Security 6 chi ghi cookie XSRF-TOKEN khi token duoc doc. Bo loc nay doc token o moi yeu cau
 * de trinh duyet (frontend) luon co cookie de gui lai bang header X-XSRF-TOKEN.
 */
final class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");
        if (token != null) {
            token.getToken();   // gay ra viec ghi cookie
        }
        chain.doFilter(request, response);
    }
}
