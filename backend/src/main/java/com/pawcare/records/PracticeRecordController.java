package com.pawcare.records;

import com.pawcare.security.AuthenticatedUserResolver;
import com.pawcare.user.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/records/{category}")
public class PracticeRecordController {
    private final PracticeRecordService records;
    private final AuthenticatedUserResolver authenticatedUsers;

    public PracticeRecordController(PracticeRecordService records, AuthenticatedUserResolver authenticatedUsers) {
        this.records = records;
        this.authenticatedUsers = authenticatedUsers;
    }

    @GetMapping
    public List<RecordResponse> list(
            @PathVariable String category,
            Authentication authentication) {
        requireSubscribedUser(authentication);
        return records.list(category)
                .stream()
                .map(RecordResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecordResponse create(
            @PathVariable String category,
            @Valid @RequestBody RecordRequest request,
            Authentication authentication) {
        requireSubscribedUser(authentication);
        PracticeRecord saved = records.create(
                category, request.name(), request.detail(), request.status(), request.meta());
        return RecordResponse.from(saved);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable String category,
            @PathVariable UUID id,
            Authentication authentication) {
        requireSubscribedUser(authentication);
        records.delete(category, id);
    }

    private void requireSubscribedUser(Authentication authentication) {
        AppUser user = authenticatedUsers.requireUser(authentication);
        if (!user.getRole().equals("ADMIN") && !user.getSubscriptionStatus().equals("ACTIVE")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An active subscription is required.");
        }
    }

    public record RecordRequest(
            @NotBlank @Size(max = 180) String name,
            @NotBlank @Size(max = 500) String detail,
            @NotBlank @Size(max = 80) String status,
            @NotBlank @Size(max = 100) String meta) {
    }

    public record RecordResponse(UUID id, String name, String detail, String status, String meta) {
        private static RecordResponse from(PracticeRecord record) {
            return new RecordResponse(record.getId(), record.getName(), record.getDetail(), record.getStatus(), record.getMeta());
        }
    }
}
