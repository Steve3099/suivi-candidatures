package fr.suivicandidatures.emailimport;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Met à jour les candidatures à partir d'e-mails, en deux temps : aperçu, puis confirmation. */
@RestController
@RequestMapping("/api/email-import")
public class EmailImportController {

    private final EmailImportService service;

    public EmailImportController(EmailImportService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public List<PreviewRow> preview(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreviewRequest request) {
        return service.preview(Long.valueOf(jwt.getSubject()), request.changes());
    }

    @PostMapping
    public ApplyResponse apply(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ApplyRequest request) {
        return service.apply(Long.valueOf(jwt.getSubject()), request.decisions());
    }
}
