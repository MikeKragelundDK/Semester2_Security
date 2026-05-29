package SSD.demoSikkerApp.security;

import SSD.demoSikkerApp.service.SecurityEventService;
import SSD.demoSikkerApp.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final LoginAttemptService loginAttemptService;
    private final SecurityEventService securityEventService;

    public LoginFailureHandler(LoginAttemptService loginAttemptService, SecurityEventService securityEventService) {
        this.loginAttemptService = loginAttemptService;
        this.securityEventService = securityEventService;
        setDefaultFailureUrl("/login?error");
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {
        String email = UserService.normalizeEmail(request.getParameter("email"));
        String ipAddress = IpAddressResolver.resolve(request);
        loginAttemptService.recordFailure(email, ipAddress);
        securityEventService.record("LOGIN_FAILED", email, null, ipAddress);
        super.onAuthenticationFailure(request, response, exception);
    }
}
