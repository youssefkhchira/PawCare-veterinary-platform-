package com.pawcare.security;

import com.pawcare.user.AppUser;
import com.pawcare.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class OidcProvisioningUserService extends OidcUserService {
    private final UserRepository users;
    private final String adminEmail;

    public OidcProvisioningUserService(
            UserRepository users,
            @Value("${app.admin-email}") String adminEmail) {
        this.users = users;
        this.adminEmail = adminEmail;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser identity = super.loadUser(request);
        String email = identity.getEmail();
        String name = identity.getFullName();

        if (email == null || !Boolean.TRUE.equals(identity.getEmailVerified())) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info_response", "A verified Google email address is required.", null));
        }

        users.findByEmailIgnoreCase(email)
                .filter(existing -> !java.util.Objects.equals(existing.getGoogleSubject(), identity.getSubject()))
                .ifPresent(existing -> {
                    throw new OAuth2AuthenticationException(
                            new OAuth2Error("invalid_user_info_response",
                                    "This email is already registered. Sign in with email and password.", null));
                });

        AppUser user = users.findByGoogleSubject(identity.getSubject()).orElseGet(() -> {
            boolean isAdmin = email.equalsIgnoreCase(adminEmail);
            return users.save(new AppUser(
                    identity.getSubject(),
                    email.toLowerCase(),
                    name == null ? email : name,
                    isAdmin ? "ADMIN" : "VETERINARIAN",
                    isAdmin ? "ACTIVE" : "INCOMPLETE"));
        });
        if (!user.getEmail().equalsIgnoreCase(email)) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info_response", "Google email does not match the linked account.", null));
        }

        return identity;
    }
}
