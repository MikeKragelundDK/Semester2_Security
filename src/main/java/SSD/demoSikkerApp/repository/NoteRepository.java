package SSD.demoSikkerApp.repository;

import SSD.demoSikkerApp.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    List<Note> findAllByOwnerEmailIn(Collection<String> emails);
}
