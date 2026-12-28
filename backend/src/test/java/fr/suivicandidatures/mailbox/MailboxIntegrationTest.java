package fr.suivicandidatures.mailbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Properties;

import com.icegreen.greenmail.store.MailFolder;
import com.icegreen.greenmail.user.GreenMailUser;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import jakarta.mail.Flags;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/** Teste la lecture d'une boîte, avec un vrai serveur IMAP local et des e-mails fictifs. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MailboxIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-de-la-boite";

    @TestConfiguration
    static class LocalServerConfiguration {

        /** Le serveur local a un certificat fictif. */
        @Bean
        @Primary
        MailboxReader localMailboxReader(Clock clock) {
            Properties properties = new Properties();
            properties.put("mail.imaps.ssl.trust", "*");
            properties.put("mail.imaps.ssl.checkserveridentity", "false");
            return new ImapMailboxReader(clock, properties);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MailboxSettingsRepository repository;

    private final ServerSetup setup = ServerSetupTest.IMAPS.dynamicPort();
    private final GreenMail server = new GreenMail(setup);
    private GreenMailUser mailbox;
    private String token;

    @BeforeEach
    void start() throws Exception {
        server.start();
        mailbox = server.setUser("alice@example.com", "alice@example.com", PASSWORD);
        String response = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"alice@example.com\", \"password\": \"motdepasse\"}"))
                .andReturn().getResponse().getContentAsString();
        token = JsonPath.read(response, "$.token");
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void savesEncryptedPasswordAndNeverReturnsIt() throws Exception {
        perform(get("/api/mailbox/settings")).andExpect(status().isNoContent());
        save("localhost", PASSWORD).andExpect(status().isOk()).andExpect(content().string(not(containsString(PASSWORD))));
        perform(get("/api/mailbox/settings"))
                .andExpect(jsonPath("$.username").value("alice@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.encryptedPassword").doesNotExist());
        assertThat(repository.findAll()).singleElement()
                .satisfies(saved -> assertThat(saved.getEncryptedPassword()).doesNotContain(PASSWORD));

        save("localhost", "").andExpect(status().isOk());
        // Un autre serveur ne doit pas recevoir le mot de passe déjà enregistré.
        save("127.0.0.1", "").andExpect(status().isUnprocessableContent());

        perform(delete("/api/mailbox/settings")).andExpect(status().isNoContent());
        perform(post("/api/mailbox/scan")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void rejectsWrongPasswordAndInvalidFields() throws Exception {
        save("localhost", "faux").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail", containsString("mot de passe d'application")));
        assertThat(repository.findAll()).isEmpty();
        save("http://exemple", PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.host").exists());
        mvc.perform(post("/api/mailbox/scan")).andExpect(status().isUnauthorized());
    }

    @Test
    void proposesChangesWithoutWritingAnything() throws Exception {
        receive("indeedapply@indeed.com", "Candidatures via Indeed : Développeur Java", 5, """
                <p>Candidature envoyée</p><h1>Développeur Java</h1><p><strong>Exemple Tech</strong> - 69003 Lyon</p>""");
        receive("rh@exemple.fr", "Votre candidature", 2, "<p>Nous vous proposons un entretien.</p>");
        receive("boutique@exemple.fr", "Votre commande", 2, "<p>Merci pour votre candidature</p>");
        receive("indeedapply@indeed.com", "Candidatures via Indeed : Trop ancien", 60, "<p>Candidature envoyée</p>");
        save("localhost", PASSWORD);

        perform(post("/api/mailbox/scan").param("days", "30")).andExpect(status().isOk())
                .andExpect(jsonPath("$.rows", hasSize(1)))
                .andExpect(jsonPath("$.rows[0].action").value("CREATE"))
                .andExpect(jsonPath("$.rows[0].change.company").value("Exemple Tech"))
                .andExpect(jsonPath("$.rows[0].change.location").value("Lyon"))
                .andExpect(jsonPath("$.subjects['1']").value("Candidatures via Indeed : Développeur Java"))
                .andExpect(jsonPath("$.toRead", hasSize(1)))
                .andExpect(jsonPath("$.toRead[0].reason").value("Entretien possible"));

        perform(get("/api/applications")).andExpect(jsonPath("$", hasSize(0)));
        assertThat(inbox().getMessages()).hasSize(4)
                .noneMatch(message -> message.getFlags().contains(Flags.Flag.SEEN));
    }

    private MailFolder inbox() throws Exception {
        return server.getManagers().getImapHostManager().getInbox(mailbox);
    }

    private void receive(String from, String subject, int daysAgo, String html) throws Exception {
        MimeMessage message = new MimeMessage((Session) null);
        message.setFrom(new InternetAddress(from));
        message.setSubject(subject, "UTF-8");
        message.setContent(html, "text/html; charset=UTF-8");
        message.saveChanges();
        inbox().appendMessage(message, new Flags(), Date.from(Instant.now().minus(daysAgo, ChronoUnit.DAYS)));
    }

    private ResultActions save(String host, String password) throws Exception {
        return perform(put("/api/mailbox/settings").contentType(MediaType.APPLICATION_JSON).content("""
                {"host": "%s", "port": %d, "username": "alice@example.com", "password": "%s"}"""
                .formatted(host, server.getImaps().getPort(), password)));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
