package fr.suivicandidatures.mailbox;

/** Identifiants en clair, gardés en mémoire le temps de la connexion. */
record MailboxAccount(String host, int port, String username, String password) {

    @Override
    public String toString() {
        return "MailboxAccount[host=%s, port=%d]".formatted(host, port);
    }
}
