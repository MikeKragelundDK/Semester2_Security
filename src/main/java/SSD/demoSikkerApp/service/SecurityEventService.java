package SSD.demoSikkerApp.service;

import SSD.demoSikkerApp.entity.SecurityEvent;
import SSD.demoSikkerApp.repository.SecurityEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityEventService {

    private static final Logger log = LoggerFactory.getLogger(SecurityEventService.class);

    private final SecurityEventRepository securityEventRepository;

    public SecurityEventService(SecurityEventRepository securityEventRepository) {
        this.securityEventRepository = securityEventRepository;
    }

    @Transactional
    public void record(String eventType, String email, Long userId, String ipAddress) {
        securityEventRepository.save(new SecurityEvent(eventType, safeEmail(email), userId, ipAddress));
        log.info("security_event type={} email={} userId={} ip={}", eventType, safeEmail(email), userId, ipAddress);
    }

    private String safeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }
}
