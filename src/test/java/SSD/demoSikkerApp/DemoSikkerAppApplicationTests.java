package SSD.demoSikkerApp;

import SSD.demoSikkerApp.entity.Note;
import SSD.demoSikkerApp.entity.User;
import SSD.demoSikkerApp.repository.NoteRepository;
import SSD.demoSikkerApp.repository.SecurityEventRepository;
import SSD.demoSikkerApp.repository.UserRepository;
import SSD.demoSikkerApp.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@AutoConfigureMockMvc
@SpringBootTest
class DemoSikkerAppApplicationTests {

    private static final String PASSWORD = "correct-horse-battery";
    private static final String REGISTER_EMAIL = "security-test-register@example.test";
    private static final String LOGIN_EMAIL = "security-test-login@example.test";
    private static final String USER_A_EMAIL = "security-test-a@example.test";
    private static final String USER_B_EMAIL = "security-test-b@example.test";
    private static final List<String> TEST_EMAILS = List.of(REGISTER_EMAIL, LOGIN_EMAIL, USER_A_EMAIL, USER_B_EMAIL);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private SecurityEventRepository securityEventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanBefore() {
        cleanTestData();
    }

    @AfterEach
    void cleanAfter() {
        cleanTestData();
    }

    @Test
    void registerCreatesUserAndStoresHashedPassword() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("email", REGISTER_EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User savedUser = userRepository.findByEmailIgnoreCase(REGISTER_EMAIL).orElseThrow();
        assertNotEquals(PASSWORD, savedUser.getPasswordHash());
        assertTrue(passwordEncoder.matches(PASSWORD, savedUser.getPasswordHash()));
    }

    @Test
    void loginWorksWithCorrectPassword() throws Exception {
        createUser(LOGIN_EMAIL);

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", LOGIN_EMAIL)
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notes"))
                .andExpect(authenticated().withUsername(LOGIN_EMAIL));
    }

    @Test
    void loginFailsWithWrongPassword() throws Exception {
        createUser(LOGIN_EMAIL);

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", LOGIN_EMAIL)
                        .param("password", "wrong-password-123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void anonymousUserIsRedirectedToLoginForNotes() throws Exception {
        mockMvc.perform(get("/notes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void userCanSeeOwnNoteButNotAnotherUsersNoteInList() throws Exception {
        User userA = createUser(USER_A_EMAIL);
        User userB = createUser(USER_B_EMAIL);
        noteRepository.save(new Note("A privat note", "Kun bruger A må se dette.", userA));
        noteRepository.save(new Note("B hemmelig note", "Kun bruger B må se dette.", userB));

        mockMvc.perform(get("/notes").with(authenticatedAs(userA)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A privat note")))
                .andExpect(content().string(not(containsString("B hemmelig note"))));
    }

    @Test
    void userCannotReadAnotherUsersNote() throws Exception {
        User userA = createUser(USER_A_EMAIL);
        User userB = createUser(USER_B_EMAIL);
        Note noteB = noteRepository.save(new Note("B note", "B content", userB));

        mockMvc.perform(get("/notes/{id}", noteB.getId()).with(authenticatedAs(userA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void userCannotEditAnotherUsersNote() throws Exception {
        User userA = createUser(USER_A_EMAIL);
        User userB = createUser(USER_B_EMAIL);
        Note noteB = noteRepository.save(new Note("B note", "B content", userB));

        mockMvc.perform(post("/notes/{id}/edit", noteB.getId())
                        .with(authenticatedAs(userA))
                        .with(csrf())
                        .param("title", "A changed this")
                        .param("content", "This should not be saved"))
                .andExpect(status().isNotFound());

        Note unchanged = noteRepository.findById(noteB.getId()).orElseThrow();
        assertTrue(unchanged.getTitle().equals("B note"));
        assertTrue(unchanged.getContent().equals("B content"));
    }

    @Test
    void userCannotDeleteAnotherUsersNote() throws Exception {
        User userA = createUser(USER_A_EMAIL);
        User userB = createUser(USER_B_EMAIL);
        Note noteB = noteRepository.save(new Note("B note", "B content", userB));

        mockMvc.perform(post("/notes/{id}/delete", noteB.getId())
                        .with(authenticatedAs(userA))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        Optional<Note> stillExists = noteRepository.findById(noteB.getId());
        assertTrue(stillExists.isPresent());
    }

    @Test
    void emptyTitleAndContentAreRejected() throws Exception {
        User userA = createUser(USER_A_EMAIL);

        mockMvc.perform(post("/notes/new")
                        .with(authenticatedAs(userA))
                        .with(csrf())
                        .param("title", "")
                        .param("content", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/form"))
                .andExpect(model().attributeHasFieldErrors("noteForm", "title", "content"));
    }

    @Test
    void csrfProtectionRejectsPostWithoutToken() throws Exception {
        User userA = createUser(USER_A_EMAIL);

        mockMvc.perform(post("/notes/new")
                        .with(authenticatedAs(userA))
                        .param("title", "CSRF test")
                        .param("content", "No token"))
                .andExpect(status().isForbidden());
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode(PASSWORD)));
    }

    private RequestPostProcessor authenticatedAs(User userEntity) {
        return user(new CustomUserDetails(userEntity));
    }

    private void cleanTestData() {
        securityEventRepository.deleteAll(securityEventRepository.findAllByEmailIn(TEST_EMAILS));
        noteRepository.deleteAll(noteRepository.findAllByOwnerEmailIn(TEST_EMAILS));
        userRepository.deleteAll(userRepository.findByEmailIn(TEST_EMAILS));
    }
}
