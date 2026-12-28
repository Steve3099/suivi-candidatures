package fr.suivicandidatures.mailbox;

import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import fr.suivicandidatures.emailimport.EmailImportService;

import org.springframework.stereotype.Service;

/** Sans transaction : la connexion à la base n'est pas gardée pendant les échanges avec la boîte mail. */
@Service
public class MailboxService {

    private static final String GMAIL = "imap.gmail.com";
    private static final int MAX_DAYS = 90;

    private final MailboxSettingsRepository repository;
    private final PasswordCipher cipher;
    private final MailboxReader reader;
    private final EmailImportService emailImport;
    private final Clock clock;

    MailboxService(MailboxSettingsRepository repository, PasswordCipher cipher, MailboxReader reader,
            EmailImportService emailImport, Clock clock) {
        this.repository = repository;
        this.cipher = cipher;
        this.reader = reader;
        this.emailImport = emailImport;
        this.clock = clock;
    }

    public Optional<MailboxSettingsResponse> settings(Long userId) {
        return repository.findById(userId).map(MailboxService::toResponse);
    }

    /** Enregistre seulement si la connexion fonctionne. */
    public MailboxSettingsResponse save(Long userId, MailboxSettingsRequest request) {
        MailboxAccount account = new MailboxAccount(request.host(), request.port(), request.username(),
                password(userId, request));
        reader.checkConnection(account);
        return toResponse(repository.save(new MailboxSettings(userId, account.host(), account.port(),
                account.username(), cipher.encrypt(userId, account.password()))));
    }

    public void delete(Long userId) {
        repository.deleteById(userId);
    }

    public ScanResponse scan(Long userId, int days) {
        MailboxSettings settings = repository.findById(userId)
                .orElseThrow(() -> new MailboxException("Configurez d'abord votre boîte mail."));
        MailboxAccount account = new MailboxAccount(settings.getHost(), settings.getPort(), settings.getUsername(),
                decrypt(userId, settings));
        LocalDate since = LocalDate.now(clock).minusDays(Math.clamp(days, 1, MAX_DAYS));
        List<MailMessage> messages = reader.read(account, since, JobMailFilter.SEARCH,
                JobMailFilter::isWorthReading);
        JobMailAnalyzer.Result result = JobMailAnalyzer.analyze(messages, account.username());
        return new ScanResponse(emailImport.preview(userId, result.changes()), result.subjects(),
                result.toRead());
    }

    private String password(Long userId, MailboxSettingsRequest request) {
        if (request.password() != null && !request.password().isBlank()) {
            // Google affiche ses mots de passe d'application en quatre groupes séparés par des espaces.
            return request.host().equalsIgnoreCase(GMAIL)
                    ? request.password().replaceAll("\\s", "")
                    : request.password();
        }
        // Le mot de passe enregistré n'est jamais envoyé à un autre serveur que le sien.
        return repository.findById(userId)
                .filter(saved -> saved.isSameAccount(request.host(), request.port(), request.username()))
                .map(saved -> decrypt(userId, saved))
                .orElseThrow(() -> new MailboxException("Saisissez le mot de passe de la boîte mail."));
    }

    private String decrypt(Long userId, MailboxSettings settings) {
        try {
            return cipher.decrypt(userId, settings.getEncryptedPassword());
        } catch (GeneralSecurityException e) {
            throw new MailboxException("Le mot de passe enregistré n'est plus lisible."
                    + " Saisissez-le à nouveau dans les paramètres.");
        }
    }

    private static MailboxSettingsResponse toResponse(MailboxSettings settings) {
        return new MailboxSettingsResponse(settings.getHost(), settings.getPort(), settings.getUsername());
    }
}
