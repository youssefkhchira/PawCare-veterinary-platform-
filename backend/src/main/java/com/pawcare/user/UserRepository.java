package com.pawcare.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByGoogleSubject(String googleSubject);

    Optional<AppUser> findByEmailIgnoreCase(String email);

    Optional<AppUser> findByStripeSubscriptionId(String stripeSubscriptionId);
}
