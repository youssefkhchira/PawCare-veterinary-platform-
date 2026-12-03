package com.pawcare.api;

import com.pawcare.billing.StripeBillingService;
import com.pawcare.security.AuthenticatedUserResolver;
import com.pawcare.user.AppUser;
import java.net.URI;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class SessionController {
    private final AuthenticatedUserResolver authenticatedUsers;
    private final StripeBillingService stripeBilling;

    public SessionController(AuthenticatedUserResolver authenticatedUsers, StripeBillingService stripeBilling) {
        this.authenticatedUsers = authenticatedUsers;
        this.stripeBilling = stripeBilling;
    }

    @GetMapping("/session")
    public SessionResponse session(Authentication authentication) {
        AppUser user = authenticatedUsers.requireUser(authentication);
        return new SessionResponse(user.getId().toString(), user.getEmail(), user.getName(),
                user.getRole(), user.getSubscriptionStatus());
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }

    @PostMapping("/billing/checkout")
    public CheckoutResponse checkout(Authentication authentication) {
        AppUser user = authenticatedUsers.requireUser(authentication);
        if (!user.getRole().equals("VETERINARIAN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only veterinarians can purchase a subscription.");
        }
        if (user.getSubscriptionStatus().equals("ACTIVE")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This account already has an active subscription.");
        }
        URI checkoutUrl = stripeBilling.createCheckout(user);
        return new CheckoutResponse(checkoutUrl.toString());
    }

    @PostMapping("/billing/webhook")
    public void webhook(
            @RequestBody byte[] body,
            @RequestHeader(name = "Stripe-Signature", required = false) String signature) {
        stripeBilling.handleWebhook(body, signature);
    }

    public record SessionResponse(String id, String email, String name, String role, String subscriptionStatus) {
    }

    public record CheckoutResponse(String checkoutUrl) {
    }
}
