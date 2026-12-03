package com.pawcare.records;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.pawcare.user.AppUser;
import com.pawcare.user.UserRepository;
import jakarta.servlet.http.Cookie;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PracticeRecordControllerTests {
    private static final String GOOGLE_SUBJECT = "google-subject-1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private PracticeRecordRepository records;

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearRecords() {
        records.deleteAll();
        users.deleteAll();
    }

    @Test
    void createsAndListsRecordsForSubscribedVeterinarians() throws Exception {
        users.save(new AppUser(GOOGLE_SUBJECT, "vet@example.com", "Dr. Vet", "VETERINARIAN", "ACTIVE"));

        mockMvc.perform(post("/api/records/patients")
                        .with(oidcLogin().idToken(token -> token.subject(GOOGLE_SUBJECT)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Milo Parker","detail":"Golden Retriever · Emma Parker","status":"New","meta":"Just now"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Milo Parker"));

        mockMvc.perform(get("/api/records/patients")
                        .with(oidcLogin().idToken(token -> token.subject(GOOGLE_SUBJECT))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Milo Parker"));
    }

    @Test
    void blocksRecordAccessForVeterinariansWithoutAnActiveSubscription() throws Exception {
        users.save(new AppUser(GOOGLE_SUBJECT, "vet@example.com", "Dr. Vet", "VETERINARIAN", "INCOMPLETE"));

        mockMvc.perform(get("/api/records/patients")
                        .with(oidcLogin().idToken(token -> token.subject(GOOGLE_SUBJECT))))
                .andExpect(status().isForbidden());
    }

    @Test
    void registersVerifiesAndSignsInWithEmailAndPassword() throws Exception {
        Cookie csrfCookie = browserCsrfCookie();
        MvcResult registrationResult = mockMvc.perform(post("/api/auth/register")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Dr. Email Vet","email":"email-vet@example.com","password":"a-long-test-password-123"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "Account created. Open the verification link to confirm your email."))
                .andExpect(jsonPath("$.verificationUrl").isNotEmpty())
                .andReturn();

        Matcher tokenMatch = Pattern.compile("\"verificationUrl\":\"http://localhost:4200/verify-email\\?token=([A-Za-z0-9_-]+)\"")
                .matcher(registrationResult.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(tokenMatch.find(), "registration response contains a verification link");

        csrfCookie = browserCsrfCookie();
        mockMvc.perform(post("/api/auth/verify-email")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s"}
                                """.formatted(tokenMatch.group(1))))
                .andExpect(status().isNoContent());

        csrfCookie = browserCsrfCookie();
        MvcResult loginResult = mockMvc.perform(post("/login/email")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "email-vet@example.com")
                        .param("password", "a-long-test-password-123"))
                .andExpect(status().isNoContent())
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertNotNull(session, "successful email sign-in establishes a session");
        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("email-vet@example.com"))
                .andExpect(jsonPath("$.role").value("VETERINARIAN"));

        mockMvc.perform(get("/api/records/patients").session(session))
                .andExpect(status().isForbidden());
    }

    private Cookie browserCsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        org.junit.jupiter.api.Assertions.assertNotNull(cookie, "CSRF bootstrap sets the browser cookie");
        return cookie;
    }

    @Test
    void rejectsEmailPasswordLoginBeforeEmailVerification() throws Exception {
        AppUser user = new AppUser(null, "unverified@example.com", "Dr. Pending", "VETERINARIAN", "INCOMPLETE");
        user.setPasswordHash(passwordEncoder.encode("a-long-test-password-123"));
        users.save(user);

        mockMvc.perform(post("/login/email")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "unverified@example.com")
                        .param("password", "a-long-test-password-123"))
                .andExpect(status().isForbidden());
    }

    @Test
    void exposesCsrfBootstrapForAnonymousEmailSignIn() throws Exception {
        mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
