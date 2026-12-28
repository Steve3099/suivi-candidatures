package fr.suivicandidatures.mailbox;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.OfferSource;
import fr.suivicandidatures.common.TextNormalizer;
import fr.suivicandidatures.emailimport.EmailChange;
import fr.suivicandidatures.mailbox.JobMail.ToRead;
import fr.suivicandidatures.mailbox.JobMail.Update;
import fr.suivicandidatures.mailbox.ScanResponse.MailToRead;

/** Regroupe les e-mails d'une même candidature : envoi, accusé de réception, puis refus donnent une seule ligne. */
final class JobMailAnalyzer {

    /** Au-delà, un nouvel envoi au même poste est une autre candidature. */
    private static final int SAME_APPLICATION_DAYS = 7;

    record Result(List<EmailChange> changes, Map<Integer, String> subjects, List<MailToRead> toRead) {
    }

    private JobMailAnalyzer() {
    }

    /** @param owner adresse de la boîte, pour ignorer les e-mails envoyés par l'utilisateur */
    static Result analyze(List<MailMessage> messages, String owner) {
        List<Group> groups = new ArrayList<>();
        List<MailToRead> toRead = new ArrayList<>();
        // Chez HelloWork, chaque candidature a son adresse, et le refus ne rappelle pas le poste.
        Map<String, Group> byHelloWorkAddress = new HashMap<>();

        messages.stream()
                .filter(message -> !message.fromAddress().equalsIgnoreCase(owner))
                .sorted(Comparator.comparing(MailMessage::receivedOn))
                .flatMap(message -> JobMailParser.parse(message).stream())
                .forEach(mail -> {
                    switch (mail) {
                        case ToRead(MailMessage message, String reason) -> toRead.add(new MailToRead(
                                message.fromName().isEmpty() ? message.fromAddress() : message.fromName(),
                                message.subject(), message.receivedOn(), reason));
                        case Update update -> {
                            String address = update.message().fromAddress();
                            Group group = byHelloWorkAddress.get(address);
                            if (group == null) {
                                group = findGroup(groups, update);
                            }
                            if (group == null) {
                                group = new Group(update);
                                groups.add(group);
                            } else {
                                group.add(update);
                            }
                            if (address.endsWith("@reply.hellowork.com")) {
                                byHelloWorkAddress.put(address, group);
                            }
                        }
                    }
                });

        List<EmailChange> changes = new ArrayList<>();
        Map<Integer, String> subjects = new TreeMap<>();
        for (Group group : groups) {
            int ref = changes.size() + 1;
            changes.add(group.toChange(ref));
            subjects.put(ref, group.subject);
        }
        return new Result(changes, subjects, toRead);
    }

    /** Null si l'e-mail parle d'une autre candidature, ou si plusieurs peuvent convenir. */
    private static Group findGroup(List<Group> groups, Update update) {
        List<Group> possible = groups.stream().filter(group -> group.accepts(update)).toList();
        return possible.stream()
                .filter(group -> samePosition(group.position, update.position()))
                .findFirst()
                .orElse(possible.size() == 1 ? possible.getFirst() : null);
    }

    private static boolean samePosition(String first, String second) {
        return first != null && second != null
                && TextNormalizer.simplify(first).equals(TextNormalizer.simplify(second));
    }

    /** « Développeur Java » et « Développeur Java Angular (H/F) » peuvent désigner le même poste. */
    private static boolean compatiblePositions(String first, String second) {
        if (first == null || second == null) {
            return true;
        }
        Set<String> firstWords = Set.copyOf(List.of(TextNormalizer.simplify(first).split(" ")));
        Set<String> secondWords = Set.copyOf(List.of(TextNormalizer.simplify(second).split(" ")));
        return firstWords.containsAll(secondWords) || secondWords.containsAll(firstWords);
    }

    private static final class Group {

        private final String company;
        private String position;
        private String location;
        private OfferSource source;
        private ApplicationStatus status;
        private LocalDate appliedOn;
        private LocalDate eventOn;
        private String subject;

        Group(Update update) {
            this.company = update.company();
            this.position = update.position();
            this.location = update.location();
            this.source = update.source();
            this.appliedOn = update.appliedOn();
            advanceTo(update);
        }

        boolean accepts(Update update) {
            if (!TextNormalizer.companyKey(company).equals(TextNormalizer.companyKey(update.company()))
                    || !compatiblePositions(position, update.position())) {
                return false;
            }
            if (update.status() == ApplicationStatus.SENT) {
                return status == ApplicationStatus.SENT
                        && ChronoUnit.DAYS.between(eventOn, update.message().receivedOn()) <= SAME_APPLICATION_DAYS;
            }
            return update.appliedOn() == null || appliedOn == null
                    || Math.abs(ChronoUnit.DAYS.between(appliedOn, update.appliedOn())) <= 1;
        }

        void add(Update update) {
            position = firstKnown(position, update.position());
            location = firstKnown(location, update.location());
            source = firstKnown(source, update.source());
            appliedOn = firstKnown(appliedOn, update.appliedOn());
            if (status == ApplicationStatus.SENT && update.status() == ApplicationStatus.REJECTED) {
                advanceTo(update);
            }
        }

        private void advanceTo(Update update) {
            status = update.status();
            eventOn = update.message().receivedOn();
            subject = update.message().subject();
        }

        EmailChange toChange(int ref) {
            return new EmailChange(ref, company, position == null ? EmailChange.UNKNOWN_POSITION : position, location,
                    source, status, appliedOn, eventOn, null);
        }

        private static <T> T firstKnown(T current, T incoming) {
            return current != null ? current : incoming;
        }
    }
}
