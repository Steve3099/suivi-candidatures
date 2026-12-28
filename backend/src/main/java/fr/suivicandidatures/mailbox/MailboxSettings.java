package fr.suivicandidatures.mailbox;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Connexion à la boîte mail d'un utilisateur. */
@Entity
public class MailboxSettings {

    @Id
    private Long userId;

    private String host;

    private int port;

    private String username;

    private String encryptedPassword;

    protected MailboxSettings() {
        // requis par JPA
    }

    public MailboxSettings(Long userId, String host, int port, String username, String encryptedPassword) {
        this.userId = userId;
        this.host = host;
        this.port = port;
        this.username = username;
        this.encryptedPassword = encryptedPassword;
    }

    public boolean isSameAccount(String otherHost, int otherPort, String otherUsername) {
        return host.equalsIgnoreCase(otherHost) && port == otherPort && username.equalsIgnoreCase(otherUsername);
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }

    public String getEncryptedPassword() {
        return encryptedPassword;
    }
}
