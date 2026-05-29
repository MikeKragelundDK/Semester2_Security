package SSD.demoSikkerApp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class NoteForm {

    @NotBlank(message = "Titel må ikke være tom.")
    @Size(max = 120, message = "Titel må højst være 120 tegn.")
    private String title;

    @NotBlank(message = "Indhold må ikke være tomt.")
    @Size(max = 5000, message = "Indhold må højst være 5000 tegn.")
    private String content;

    public NoteForm() {
    }

    public NoteForm(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
