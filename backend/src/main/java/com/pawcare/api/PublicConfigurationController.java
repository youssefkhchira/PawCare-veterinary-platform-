package com.pawcare.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
public class PublicConfigurationController {
    private final boolean googleSignInEnabled;

    public PublicConfigurationController(
            @Value("${app.auth.google-enabled:false}") boolean googleSignInEnabled) {
        this.googleSignInEnabled = googleSignInEnabled;
    }

    @GetMapping
    public PublicConfiguration configuration() {
        return new PublicConfiguration(googleSignInEnabled);
    }

    public record PublicConfiguration(boolean googleSignInEnabled) {
    }
}
