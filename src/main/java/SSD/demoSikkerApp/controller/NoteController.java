package SSD.demoSikkerApp.controller;

import SSD.demoSikkerApp.dto.NoteForm;
import SSD.demoSikkerApp.entity.Note;
import SSD.demoSikkerApp.security.CustomUserDetails;
import SSD.demoSikkerApp.security.IpAddressResolver;
import SSD.demoSikkerApp.service.NoteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/notes")
    public String list(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        model.addAttribute("notes", noteService.findAllForCurrentUser(currentUser.getId()));
        return "notes/list";
    }

    @GetMapping("/notes/new")
    public String newForm(Model model) {
        model.addAttribute("noteForm", new NoteForm());
        addFormAttributes(model, "Ny note", "/notes/new", "Opret note");
        return "notes/form";
    }

    @PostMapping("/notes/new")
    public String create(
            @Valid @ModelAttribute("noteForm") NoteForm noteForm,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest request,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            addFormAttributes(model, "Ny note", "/notes/new", "Opret note");
            return "notes/form";
        }

        Note note = noteService.createForCurrentUser(
                noteForm,
                currentUser.getId(),
                currentUser.getEmail(),
                IpAddressResolver.resolve(request)
        );
        return "redirect:/notes/" + note.getId();
    }

    @GetMapping("/notes/{id}")
    public String show(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            Model model
    ) {
        model.addAttribute("note", noteService.findByIdForCurrentUser(id, currentUser.getId()));
        return "notes/show";
    }

    @GetMapping("/notes/{id}/edit")
    public String editForm(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            Model model
    ) {
        Note note = noteService.findByIdForCurrentUser(id, currentUser.getId());
        model.addAttribute("noteForm", new NoteForm(note.getTitle(), note.getContent()));
        addFormAttributes(model, "Rediger note", "/notes/" + id + "/edit", "Gem ændringer");
        return "notes/form";
    }

    @PostMapping("/notes/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("noteForm") NoteForm noteForm,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest request,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            addFormAttributes(model, "Rediger note", "/notes/" + id + "/edit", "Gem ændringer");
            return "notes/form";
        }

        noteService.updateForCurrentUser(
                id,
                noteForm,
                currentUser.getId(),
                currentUser.getEmail(),
                IpAddressResolver.resolve(request)
        );
        return "redirect:/notes/" + id;
    }

    @PostMapping("/notes/{id}/delete")
    public String delete(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest request
    ) {
        noteService.deleteForCurrentUser(id, currentUser.getId(), currentUser.getEmail(), IpAddressResolver.resolve(request));
        return "redirect:/notes";
    }

    private void addFormAttributes(Model model, String pageTitle, String formAction, String submitLabel) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("formAction", formAction);
        model.addAttribute("submitLabel", submitLabel);
    }
}
