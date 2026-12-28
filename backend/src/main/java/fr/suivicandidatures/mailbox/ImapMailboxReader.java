package fr.suivicandidatures.mailbox;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.function.BiPredicate;

import org.eclipse.angus.mail.imap.IMAPFolder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.mail.Address;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.FetchProfile;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.ReceivedDateTerm;
import jakarta.mail.search.SearchTerm;

/**
 * Lit une boîte en IMAP, toujours chiffré (TLS). La boîte n'est jamais modifiée : le dossier est ouvert
 * en lecture seule et les messages sont demandés avec PEEK, qui ne les marque pas comme lus.
 */
@Component
class ImapMailboxReader implements MailboxReader {

    static final int MAX_MESSAGES = 400;

    private static final Logger log = LoggerFactory.getLogger(ImapMailboxReader.class);

    private final Clock clock;
    private final Properties properties = new Properties();

    @Autowired
    ImapMailboxReader(Clock clock) {
        this(clock, new Properties());
    }

    /** Les tests ajoutent le certificat de leur serveur fictif. */
    ImapMailboxReader(Clock clock, Properties extraProperties) {
        this.clock = clock;
        properties.put("mail.imaps.peek", "true");
        properties.put("mail.imaps.ssl.checkserveridentity", "true");
        properties.put("mail.imaps.connectiontimeout", "10000");
        properties.put("mail.imaps.timeout", "30000");
        properties.put("mail.imaps.writetimeout", "10000");
        properties.putAll(extraProperties);
    }

    @Override
    public void checkConnection(MailboxAccount account) {
        withFolder(account, folder -> null);
    }

    @Override
    public List<MailMessage> read(MailboxAccount account, LocalDate since, SearchTerm search,
            BiPredicate<String, String> worthReading) {
        return withFolder(account, folder -> {
            Date sinceDate = Date.from(since.atStartOfDay(clock.getZone()).toInstant());
            Message[] found = folder.search(
                    new AndTerm(new ReceivedDateTerm(ComparisonTerm.GE, sinceDate), search));
            Message[] latest = Arrays.copyOfRange(found, Math.max(0, found.length - MAX_MESSAGES), found.length);
            FetchProfile headers = new FetchProfile();
            headers.add(FetchProfile.Item.ENVELOPE);
            headers.add(FetchProfile.Item.CONTENT_INFO);
            folder.fetch(latest, headers);

            List<MailMessage> messages = new ArrayList<>();
            for (Message message : latest) {
                try {
                    InternetAddress sender = sender(message);
                    if (worthReading.test(orEmpty(sender.getAddress()), orEmpty(message.getSubject()))) {
                        messages.add(toMailMessage(message, sender));
                    }
                } catch (IOException | MessagingException | RuntimeException e) {
                    if (!folder.isOpen()) {
                        throw new MessagingException("Connexion perdue");
                    }
                    // Un message mal formé ne doit pas empêcher de lire les autres.
                    log.warn("E-mail illisible ignoré ({})", e.getClass().getSimpleName());
                }
            }
            return messages;
        });
    }

    private static InternetAddress sender(Message message) throws MessagingException {
        Address[] from = message.getFrom();
        return from != null && from.length > 0 && from[0] instanceof InternetAddress address
                ? address
                : new InternetAddress();
    }

    private MailMessage toMailMessage(Message message, InternetAddress sender) throws MessagingException, IOException {
        LocalDate receivedOn = message.getReceivedDate().toInstant().atZone(clock.getZone()).toLocalDate();
        return new MailMessage(orEmpty(sender.getAddress()), orEmpty(sender.getPersonal()),
                orEmpty(message.getSubject()), MailText.of(message), receivedOn);
    }

    private <T> T withFolder(MailboxAccount account, FolderAction<T> action) {
        // Le journal d'Angus Mail contient les échanges avec le serveur : il reste désactivé.
        try (Store store = Session.getInstance(properties).getStore("imaps")) {
            store.connect(account.host(), account.port(), account.username(), account.password());
            try (Folder folder = mainFolder(store)) {
                folder.open(Folder.READ_ONLY);
                return action.apply(folder);
            }
        } catch (AuthenticationFailedException e) {
            throw new MailboxException("La boîte mail refuse la connexion. Vérifiez l'adresse et le mot de passe."
                    + " Avec Gmail, il faut un mot de passe d'application.");
        } catch (MessagingException e) {
            log.warn("Boîte mail injoignable ({})", e.getClass().getSimpleName());
            throw new MailboxException("La boîte mail ne répond pas."
                    + " Vérifiez le serveur et le port, puis réessayez.");
        }
    }

    /** Gmail range les e-mails archivés dans « Tous les messages », dont le nom dépend de la langue. */
    private static Folder mainFolder(Store store) throws MessagingException {
        for (Folder folder : store.getDefaultFolder().list("*")) {
            if (folder instanceof IMAPFolder imap && Arrays.asList(imap.getAttributes()).contains("\\All")) {
                return folder;
            }
        }
        return store.getFolder("INBOX");
    }

    private static String orEmpty(String text) {
        return text == null ? "" : text.strip();
    }

    @FunctionalInterface
    private interface FolderAction<T> {
        T apply(Folder folder) throws MessagingException;
    }
}
