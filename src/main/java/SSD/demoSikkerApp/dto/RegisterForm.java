package SSD.demoSikkerApp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    @NotBlank(message = "Email er påkrævet.")
    @Email(message = "Indtast en gyldig email.")
    @Size(max = 254, message = "Email må højst være 254 tegn.")
    private String email;

    @NotBlank(message = "Password er påkrævet.")
    @Size(min = 12, max = 128, message = "Password skal være mindst 12 tegn.")
    private String password;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
