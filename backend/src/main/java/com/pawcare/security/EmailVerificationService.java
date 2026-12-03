package com.pawcare.security;

import com.pawcare.user.AppUser;
import com.pawcare.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailVerificationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailVerificationService.class);

    private final UserRepository users;
    private final EmailVerificationTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String adminEmail;
    private final String frontendUrl;
    private final String fromAddress;
    private final String deliveryMode;
    private final boolean localSubscriptionActive;

    public EmailVerificationService(
            UserRepository users,
            EmailVerificationTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${app.admin-email}") String adminEmail,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${app.mail-from}") String fromAddress,
            @Value("${app.mail.delivery:smtp}") String deliveryMode,
            @Value("${app.billing.local-active:false}") boolean localSubscriptionActive) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.adminEmail = adminEmail;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.fromAddress = fromAddress;
        this.deliveryMode = deliveryMode;
        this.localSubscriptionActive = localSubscriptionActive;
    }

    @Transactional
    public String register(String name, String email, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The administrator account must sign in with Google.");
        }
        if (users.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        AppUser user = new AppUser(null, normalizedEmail, name.trim(), "VETERINARIAN", "INCOMPLETE");
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        users.save(user);

        byte[] randomToken = new byte[32];
        RANDOM.nextBytes(randomToken);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
        tokens.deleteByUserId(user.getId());
        tokens.save(new EmailVerificationToken(
                user.getId(),
                hash(rawToken),
                Instant.now().plus(24, ChronoUnit.HOURS)));

        String verificationUrl = "%s/verify-email?token=%s".formatted(frontendUrl, rawToken);
        if (deliveryMode.equalsIgnoreCase("console")) {
            LOGGER.info("Local email verification link for {}: {}", normalizedEmail, verificationUrl);
        } else if (deliveryMode.equalsIgnoreCase("smtp")) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(normalizedEmail);
            message.setSubject("Verify your PawCare email");
            message.setText("""
                    Hello %s,

                    Verify your email address to activate your PawCare veterinarian account:
                    %s

                    This link expires in 24 hours. If you did not create this account, you can ignore this message.
                    """.formatted(user.getName(), verificationUrl));
            mailSender.send(message);
        } else {
            throw new IllegalStateException("Unsupported verification email delivery mode: " + deliveryMode);
        }
        return verificationUrl;
    }

    @Transactional
    public void verify(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 128) {
            throw invalidToken();
        }
        EmailVerificationToken token = tokens.findByTokenHash(hash(rawToken))
                .orElseThrow(EmailVerificationService::invalidToken);
        if (token.getExpiresAt().isBefore(Instant.now())) {
            tokens.delete(token);
            throw invalidToken();
        }
        AppUser user = users.findById(token.getUserId())
                .orElseThrow(EmailVerificationService::invalidToken);
        user.verifyEmail();
        if (localSubscriptionActive && user.getRole().equals("VETERINARIAN")) {
            user.activateLocalSubscription();
        }
        users.save(user);
        tokens.delete(token);
    }

    private static String hash(String rawToken) {
        try {
            return java.util.HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private static ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This email verification link is invalid or expired.");
    }
}
