package SSD.demoSikkerApp.security;

import SSD.demoSikkerApp.service.UserService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(10);

    private final Map<String, AttemptBucket> attemptsByEmail = new ConcurrentHashMap<>();
    private final Map<String, AttemptBucket> attemptsByIp = new ConcurrentHashMap<>();

    public boolean isBlocked(String email, String ipAddress) {
        Instant now = Instant.now();
        return isBlocked(attemptsByEmail.get(emailKey(email)), now)
                || isBlocked(attemptsByIp.get(ipKey(ipAddress)), now);
    }

    public void recordFailure(String email, String ipAddress) {
        Instant now = Instant.now();
        increment(attemptsByEmail, emailKey(email), now);
        increment(attemptsByIp, ipKey(ipAddress), now);
    }

    public void recordSuccess(String email, String ipAddress) {
        attemptsByEmail.remove(emailKey(email));
        attemptsByIp.remove(ipKey(ipAddress));
    }

    private void increment(Map<String, AttemptBucket> attempts, String key, Instant now) {
        attempts.compute(key, (ignored, bucket) -> {
            if (bucket == null || bucket.lastFailure.plus(WINDOW).isBefore(now)) {
                return new AttemptBucket(1, now);
            }
            return new AttemptBucket(bucket.failures + 1, now);
        });
    }

    private boolean isBlocked(AttemptBucket bucket, Instant now) {
        if (bucket == null) {
            return false;
        }
        if (bucket.lastFailure.plus(BLOCK_DURATION).isBefore(now)) {
            return false;
        }
        return bucket.failures >= MAX_FAILED_ATTEMPTS;
    }

    private String emailKey(String email) {
        String normalized = UserService.normalizeEmail(email);
        return normalized.isBlank() ? "unknown-email" : normalized;
    }

    private String ipKey(String ipAddress) {
        return ipAddress == null || ipAddress.isBlank() ? "unknown-ip" : ipAddress.trim();
    }

    private record AttemptBucket(int failures, Instant lastFailure) {
    }
}
