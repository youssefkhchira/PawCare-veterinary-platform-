package com.pawcare.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    private UUID id;

    @Column(name = "google_subject", unique = true)
    private String googleSubject;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "email_verified", nullable = false, columnDefinition = "boolean not null default true")
    private boolean emailVerified;

    @Column(nullable = false)
    private String role;

    @Column(name = "subscription_status", nullable = false)
    private String subscriptionStatus;

    @Column(name = "stripe_customer_id")
    private String stripeCustomerId;

    @Column(name = "stripe_subscription_id", unique = true)
    private String stripeSubscriptionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(String googleSubject, String email, String name, String role, String subscriptionStatus) {
        this.id = UUID.randomUUID();
        this.googleSubject = googleSubject;
        this.email = email;
        this.name = name;
        this.role = role;
        this.subscriptionStatus = subscriptionStatus;
        this.emailVerified = googleSubject != null;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getGoogleSubject() {
        return googleSubject;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public String getRole() {
        return role;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public String getStripeSubscriptionId() {
        return stripeSubscriptionId;
    }

    public void activateSubscription(String customerId, String subscriptionId) {
        this.subscriptionStatus = "ACTIVE";
        this.stripeCustomerId = customerId;
        this.stripeSubscriptionId = subscriptionId;
    }

    public void activateLocalSubscription() {
        this.subscriptionStatus = "ACTIVE";
    }

    public void cancelSubscription() {
        this.subscriptionStatus = "CANCELLED";
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void verifyEmail() {
        this.emailVerified = true;
    }
}
