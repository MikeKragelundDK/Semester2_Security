package SSD.demoSikkerApp.security;

import SSD.demoSikkerApp.service.SecurityEventService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final LoginAttemptService loginAttemptService;
    private final SecurityEventService securityEventService;

    public LoginSuccessHandler(LoginAttemptService loginAttemptService, SecurityEventService securityEventService) {
        this.loginAttemptService = loginAttemptService;
        this.securityEventService = securityEventService;
        setDefaultTargetUrl("/notes");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        String email = authentication.getName();
        Long userId = null;
        if (authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            userId = userDetails.getId();
        }
        String ipAddress = IpAddressResolver.resolve(request);
        loginAttemptService.recordSuccess(email, ipAddress);
        securityEventService.record("LOGIN_SUCCESS", email, userId, ipAddress);
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
