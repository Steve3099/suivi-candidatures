package fr.suivicandidatures.mailbox;

import java.time.LocalDate;

import fr.suivicandidatures.application.ApplicationStatus;
import fr.suivicandidatures.application.OfferSource;

/** Ce qu'un e-mail de candidature apprend. */
sealed interface JobMail {

    MailMessage message();

    /**
     * @param position null si l'e-mail ne l'indique pas
     * @param status   SENT ou REJECTED
     */
    record Update(MailMessage message, String company, String position, String location, OfferSource source,
            ApplicationStatus status, LocalDate appliedOn) implements JobMail {
    }

    /** L'e-mail compte, mais il faut le lire pour savoir quoi faire. */
    record ToRead(MailMessage message, String reason) implements JobMail {
    }
}
