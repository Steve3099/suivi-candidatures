package fr.suivicandidatures.mailbox;

/** La boîte mail ne peut pas être lue. Le message est affiché à l'utilisateur, sans détail technique. */
public class MailboxException extends RuntimeException {

    public MailboxException(String message) {
        super(message);
    }
}
