package com.pawcare.api;

import com.pawcare.security.EmailVerificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/auth")
public class EmailRegistrationController {
    private final EmailVerificationService emailVerification;
    private final boolean exposeVerificationLink;

    public EmailRegistrationController(
            EmailVerificationService emailVerification,
            @Value("${app.mail.expose-verification-link:false}") boolean exposeVerificationLink) {
        this.emailVerification = emailVerification;
        this.exposeVerificationLink = exposeVerificationLink;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RegistrationResponse register(@Valid @RequestBody RegistrationRequest request) {
        String verificationUrl = emailVerification.register(request.name(), request.email(), request.password());
        return new RegistrationResponse(
                exposeVerificationLink
                        ? "Account created. Open the verification link to confirm your email."
                        : "Check your email for a verification link.",
                exposeVerificationLink ? verificationUrl : null);
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody VerificationRequest request) {
        emailVerification.verify(request.token());
    }

    public record RegistrationRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 128) String password) {
    }

    public record VerificationRequest(@NotBlank @Size(max = 128) String token) {
    }

    public record RegistrationResponse(String message, String verificationUrl) {
    }
}
