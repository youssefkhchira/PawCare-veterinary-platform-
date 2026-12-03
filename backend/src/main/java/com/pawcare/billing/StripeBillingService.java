package com.pawcare.billing;

import com.pawcare.user.AppUser;
import com.pawcare.user.UserRepository;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class StripeBillingService {
    private static final long SIGNATURE_TOLERANCE_SECONDS = 300;

    private final RestClient stripe;
    private final ObjectMapper objectMapper;
    private final UserRepository users;
    private final String apiSecret;
    private final String priceId;
    private final String webhookSecret;
    private final String frontendUrl;

    public StripeBillingService(
            ObjectMapper objectMapper,
            UserRepository users,
            @Value("${stripe.api-secret:}") String apiSecret,
            @Value("${stripe.price-id:}") String priceId,
            @Value("${stripe.webhook-secret:}") String webhookSecret,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.stripe = RestClient.builder().baseUrl("https://api.stripe.com/v1").build();
        this.objectMapper = objectMapper;
        this.users = users;
        this.apiSecret = apiSecret;
        this.priceId = priceId;
        this.webhookSecret = webhookSecret;
        this.frontendUrl = frontendUrl;
    }

    public URI createCheckout(AppUser user) {
        if (apiSecret.isBlank() || priceId.isBlank()) {
            throw new IllegalStateException("Stripe checkout is not configured. Set STRIPE_SECRET_KEY and STRIPE_PRICE_ID.");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("mode", "subscription");
        form.add("line_items[0][price]", priceId);
        form.add("line_items[0][quantity]", "1");
        form.add("client_reference_id", user.getId().toString());
        form.add("customer_email", user.getEmail());
        form.add("success_url", frontendUrl + "/dashboard?subscription=success");
        form.add("cancel_url", frontendUrl + "/billing?subscription=cancelled");

        Map<?, ?> session = stripe.post()
                .uri("/checkout/sessions")
                .headers(headers -> headers.setBasicAuth(apiSecret, ""))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        Object url = session == null ? null : session.get("url");
        if (!(url instanceof String checkoutUrl) || checkoutUrl.isBlank()) {
            throw new IllegalStateException("Stripe did not return a checkout URL.");
        }
        return URI.create(checkoutUrl);
    }

    public void handleWebhook(byte[] body, String signatureHeader) {
        if (webhookSecret.isBlank()) {
            throw new IllegalStateException("Stripe webhook is not configured. Set STRIPE_WEBHOOK_SECRET.");
        }
        verifySignature(body, signatureHeader);
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Stripe webhook payload is invalid.", exception);
        }
        String type = event.path("type").asString("");
        JsonNode data = event.path("data").path("object");
        if (type.equals("customer.subscription.deleted")) {
            String subscriptionId = data.path("id").asString("");
            users.findByStripeSubscriptionId(subscriptionId).ifPresent(user -> {
                user.cancelSubscription();
                users.save(user);
            });
            return;
        }
        if (!type.equals("checkout.session.completed") && !type.equals("checkout.session.async_payment_succeeded")) return;
        if (type.equals("checkout.session.completed")) {
            String paymentStatus = data.path("payment_status").asString("");
            if (!paymentStatus.equals("paid") && !paymentStatus.equals("no_payment_required")) return;
        }
        String reference = data.path("client_reference_id").asString("");
        if (reference.isBlank()) {
            throw new IllegalArgumentException("Stripe checkout event is missing its client reference.");
        }
        AppUser user = users.findById(java.util.UUID.fromString(reference))
                .orElseThrow(() -> new IllegalArgumentException("Stripe checkout user was not found."));
        user.activateSubscription(data.path("customer").asString(""), data.path("subscription").asString(""));
        users.save(user);
    }

    private void verifySignature(byte[] body, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new IllegalArgumentException("Stripe signature header is required.");
        }
        String timestamp = null;
        String signature = null;
        for (String part : signatureHeader.split(",")) {
            String[] pair = part.split("=", 2);
            if (pair.length != 2) continue;
            if (pair[0].equals("t")) timestamp = pair[1];
            if (pair[0].equals("v1")) signature = pair[1];
        }
        if (timestamp == null || signature == null) {
            throw new IllegalArgumentException("Stripe signature header is invalid.");
        }
        long signedAt;
        try {
            signedAt = Long.parseLong(timestamp);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Stripe signature timestamp is invalid.", exception);
        }
        if (Math.abs(Instant.now().getEpochSecond() - signedAt) > SIGNATURE_TOLERANCE_SECONDS) {
            throw new IllegalArgumentException("Stripe webhook signature has expired.");
        }
        byte[] received;
        try {
            received = HexFormat.of().parseHex(signature);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Stripe webhook signature is invalid.", exception);
        }
        byte[] expected;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            expected = mac.doFinal((timestamp + "." + new String(body, StandardCharsets.UTF_8))
                    .getBytes(StandardCharsets.UTF_8));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Stripe webhook signature is invalid.", exception);
        }
        if (!MessageDigest.isEqual(expected, received)) {
            throw new IllegalArgumentException("Stripe webhook signature is invalid.");
        }
    }
}
