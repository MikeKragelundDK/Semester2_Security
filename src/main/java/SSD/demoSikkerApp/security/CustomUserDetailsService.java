package SSD.demoSikkerApp.security;

import SSD.demoSikkerApp.entity.User;
import SSD.demoSikkerApp.repository.UserRepository;
import SSD.demoSikkerApp.service.UserService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(UserService.normalizeEmail(email))
                .orElseThrow(() -> new UsernameNotFoundException("Bruger ikke fundet."));
        return new CustomUserDetails(user);
    }
}
