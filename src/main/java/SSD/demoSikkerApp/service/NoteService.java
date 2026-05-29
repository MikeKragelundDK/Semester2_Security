package SSD.demoSikkerApp.service;

import SSD.demoSikkerApp.dto.NoteForm;
import SSD.demoSikkerApp.entity.Note;
import SSD.demoSikkerApp.entity.User;
import SSD.demoSikkerApp.repository.NoteRepository;
import SSD.demoSikkerApp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final SecurityEventService securityEventService;

    public NoteService(NoteRepository noteRepository, UserRepository userRepository, SecurityEventService securityEventService) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.securityEventService = securityEventService;
    }

    @Transactional(readOnly = true)
    public List<Note> findAllForCurrentUser(Long currentUserId) {
        return noteRepository.findAllByOwnerIdOrderByUpdatedAtDesc(currentUserId);
    }

    @Transactional(readOnly = true)
    public Note findByIdForCurrentUser(Long noteId, Long currentUserId) {
        return noteRepository.findByIdAndOwnerId(noteId, currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note ikke fundet."));
    }

    @Transactional
    public Note createForCurrentUser(NoteForm form, Long currentUserId, String currentUserEmail, String ipAddress) {
        User owner = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bruger ikke fundet."));
        Note note = new Note(form.getTitle().trim(), form.getContent().trim(), owner);
        Note saved = noteRepository.save(note);
        securityEventService.record("NOTE_CREATED", currentUserEmail, currentUserId, ipAddress);
        return saved;
    }

    @Transactional
    public Note updateForCurrentUser(Long noteId, NoteForm form, Long currentUserId, String currentUserEmail, String ipAddress) {
        Note note = findByIdForCurrentUser(noteId, currentUserId);
        note.setTitle(form.getTitle().trim());
        note.setContent(form.getContent().trim());
        securityEventService.record("NOTE_UPDATED", currentUserEmail, currentUserId, ipAddress);
        return note;
    }

    @Transactional
    public void deleteForCurrentUser(Long noteId, Long currentUserId, String currentUserEmail, String ipAddress) {
        Note note = findByIdForCurrentUser(noteId, currentUserId);
        noteRepository.delete(note);
        securityEventService.record("NOTE_DELETED", currentUserEmail, currentUserId, ipAddress);
    }
}
