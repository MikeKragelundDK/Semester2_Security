package SSD.demoSikkerApp.repository;

import SSD.demoSikkerApp.entity.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    List<SecurityEvent> findAllByEmailIn(Collection<String> emails);
}
