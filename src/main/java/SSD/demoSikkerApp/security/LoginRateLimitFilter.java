package SSD.demoSikkerApp.security;

import SSD.demoSikkerApp.service.SecurityEventService;
import SSD.demoSikkerApp.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Profile("!scan")
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final LoginAttemptService loginAttemptService;
    private final SecurityEventService securityEventService;

    public LoginRateLimitFilter(LoginAttemptService loginAttemptService, SecurityEventService securityEventService) {
        this.loginAttemptService = loginAttemptService;
        this.securityEventService = securityEventService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (isLoginPost(request)) {
            String email = UserService.normalizeEmail(request.getParameter("email"));
            String ipAddress = IpAddressResolver.resolve(request);
            if (loginAttemptService.isBlocked(email, ipAddress)) {
                securityEventService.record("LOGIN_BLOCKED", email, null, ipAddress);
                response.sendRedirect(request.getContextPath() + "/login?blocked");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isLoginPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod()) && "/login".equals(request.getServletPath());
    }
}
