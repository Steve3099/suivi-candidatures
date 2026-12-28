package fr.suivicandidatures.mailbox;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mailbox")
public class MailboxController {

    private final MailboxService service;

    public MailboxController(MailboxService service) {
        this.service = service;
    }

    /** Répond 204 si aucune boîte n'est configurée. */
    @GetMapping("/settings")
    public ResponseEntity<MailboxSettingsResponse> settings(@AuthenticationPrincipal Jwt jwt) {
        return service.settings(userId(jwt)).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/settings")
    public MailboxSettingsResponse save(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MailboxSettingsRequest request) {
        return service.save(userId(jwt), request);
    }

    @DeleteMapping("/settings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt) {
        service.delete(userId(jwt));
    }

    /** Lit la boîte et propose des changements. N'écrit rien, ni dans la boîte ni dans les candidatures. */
    @PostMapping("/scan")
    public ScanResponse scan(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) {
        return service.scan(userId(jwt), days);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
