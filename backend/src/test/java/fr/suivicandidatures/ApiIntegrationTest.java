package fr.suivicandidatures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.ZoneId;

import com.jayway.jsonpath.JsonPath;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Teste l'API complète (sécurité, validation, base PostgreSQL). Chaque test est annulé à la fin. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private String alice;

    @BeforeEach
    void createUser() throws Exception {
        alice = register("alice@example.com");
    }

    @Test
    void rejectsRequestsWithoutValidToken() throws Exception {
        mvc.perform(get("/api/applications")).andExpect(status().isUnauthorized());
        mvc.perform(as("not-a-token", get("/api/applications"))).andExpect(status().isUnauthorized());
    }

    @Test
    void logsInWithAnyEmailCaseAndRejectsWrongPassword() throws Exception {
        mvc.perform(json(post("/api/auth/login"), credentials("Alice@Example.com", "motdepasse")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(json(post("/api/auth/login"), credentials("alice@example.com", "mauvais-mot")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou mot de passe incorrect"));
        mvc.perform(json(post("/api/auth/login"), credentials("inconnu@example.com", "motdepasse")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou mot de passe incorrect"));
    }

    @Test
    void rejectsDuplicateEmailAndInvalidPasswords() throws Exception {
        mvc.perform(json(post("/api/auth/register"), credentials("ALICE@example.com", "motdepasse")))
                .andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/register"), credentials("bob@example.com", "court")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        mvc.perform(json(post("/api/auth/register"), credentials("bob@example.com", "é".repeat(40))))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/auth/login"), credentials("alice@example.com", "x".repeat(100))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsReadsUpdatesAndDeletes() throws Exception {
        long id = create(alice, "Acme", "SENT", null);

        mvc.perform(as(alice, get("/api/applications/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company").value("Acme"))
                .andExpect(jsonPath("$.location").isEmpty());

        mvc.perform(as(alice, json(put("/api/applications/" + id), application("Acme France", "INTERVIEW", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company").value("Acme France"))
                .andExpect(jsonPath("$.status").value("INTERVIEW"));

        mvc.perform(as(alice, delete("/api/applications/" + id))).andExpect(status().isNoContent());
        mvc.perform(as(alice, get("/api/applications/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void validatesFields() throws Exception {
        String body = """
                {"company": " ", "position": "Dev", "offerUrl": "javascript:alert(1)"}
                """;
        mvc.perform(as(alice, json(post("/api/applications"), body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.company").exists())
                .andExpect(jsonPath("$.errors.offerUrl").exists())
                .andExpect(jsonPath("$.errors.status").exists());
    }

    @Test
    void neverExposesAnotherUsersApplications() throws Exception {
        long id = create(alice, "Acme", "SENT", null);
        String bob = register("bob@example.com");

        mvc.perform(as(bob, get("/api/applications"))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(as(bob, get("/api/applications/" + id))).andExpect(status().isNotFound());
        mvc.perform(as(bob, json(put("/api/applications/" + id), application("Piraté", "OFFER", null))))
                .andExpect(status().isNotFound());
        mvc.perform(as(bob, delete("/api/applications/" + id))).andExpect(status().isNotFound());
        mvc.perform(as(alice, get("/api/applications/" + id))).andExpect(jsonPath("$.company").value("Acme"));
    }

    @Test
    void filtersByStatusTextAndFollowUp() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Paris"));
        create(alice, "Acme", "SENT", today);
        create(alice, "100% Web", "SENT", today.plusDays(5));
        create(alice, "Globex", "REJECTED", today);

        mvc.perform(as(alice, get("/api/applications"))).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(as(alice, get("/api/applications").param("status", "SENT")))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(as(alice, get("/api/applications").param("q", "GLOB")))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(as(alice, get("/api/applications").param("q", "100%")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].company").value("100% Web"));
        mvc.perform(as(alice, get("/api/applications").param("followUpDue", "true")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].company").value("Acme"));
    }

    @Test
    void summarizesApplications() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Paris"));
        create(alice, "Acme", "SENT", today);
        create(alice, "Globex", "REJECTED", today);

        mvc.perform(as(alice, get("/api/applications/summary")))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.followUpsDue").value(1))
                .andExpect(jsonPath("$.byStatus.SENT").value(1))
                .andExpect(jsonPath("$.byStatus.OFFER").value(0));
    }

    @Test
    void exportsApplicationsSentBetweenTwoDates() throws Exception {
        createSent("Trop tôt", "SENT", "2026-11-30");
        createSent("Dernier jour", "REJECTED", "2026-12-31");
        createSent("=1+1", "SENT", "2026-12-01");
        createSent("Pas envoyée", "TO_SEND", "2026-12-10");
        String bob = register("bob@example.com");

        byte[] file = mvc.perform(as(alice, export("2026-12-01", "2026-12-31")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"candidatures_2026-12-01_2026-12-31.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(2);
            // Un texte qui commence par « = » ne doit pas devenir une formule.
            assertThat(sheet.getRow(1).getCell(0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("=1+1");
            assertThat(sheet.getRow(1).getCell(3).getStringCellValue()).isEqualTo("LinkedIn");
            assertThat(sheet.getRow(1).getCell(5).getLocalDateTimeCellValue().toLocalDate())
                    .isEqualTo(LocalDate.of(2026, 12, 1));
            assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("Dernier jour");
            assertThat(sheet.getRow(2).getCell(4).getStringCellValue()).isEqualTo("Refusée");
        }

        mvc.perform(as(bob, export("2026-12-01", "2026-12-31"))).andExpect(status().isNotFound());
        mvc.perform(as(alice, export("2026-12-31", "2026-12-01"))).andExpect(status().isBadRequest());
        mvc.perform(as(alice, export("hier", "2026-12-01"))).andExpect(status().isBadRequest());
    }

    @Test
    void storesOfferSourceAndRejectsUnknownOnes() throws Exception {
        createSent("Acme", "SENT", "2026-12-01");
        mvc.perform(as(alice, get("/api/applications"))).andExpect(jsonPath("$[0].source").value("LINKEDIN"));
        mvc.perform(as(alice, json(post("/api/applications"),
                        "{\"company\": \"A\", \"position\": \"B\", \"status\": \"SENT\", \"source\": \"MYSPACE\"}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void keepsHistoryOfWhatChanged() throws Exception {
        long id = create(alice, "Acme", "TO_SEND", null);
        String update = """
                {"company": "Acme", "position": "Développeur Java", "status": "SENT",
                 "appliedOn": "2026-12-26", "notes": "Contact : Alex"}
                """;
        mvc.perform(as(alice, json(put("/api/applications/" + id), update))).andExpect(status().isOk());
        // Enregistrer sans rien changer n'ajoute rien à l'historique.
        mvc.perform(as(alice, json(put("/api/applications/" + id), update))).andExpect(status().isOk());

        mvc.perform(as(alice, get("/api/applications/" + id + "/history")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].origin").value("MANUAL"))
                .andExpect(jsonPath("$[0].changes", hasSize(3)))
                .andExpect(jsonPath("$[0].changes[0].field").value("STATUS"))
                .andExpect(jsonPath("$[0].changes[0].oldValue").value("TO_SEND"))
                .andExpect(jsonPath("$[0].changes[0].newValue").value("SENT"))
                .andExpect(jsonPath("$[0].changes[1].newValue").value("2026-12-26"))
                .andExpect(jsonPath("$[0].changes[2].field").value("NOTES"))
                .andExpect(jsonPath("$[0].changes[2].newValue").isEmpty())
                .andExpect(jsonPath("$[1].changes[0].field").value("CREATION"));

        String bob = register("bob@example.com");
        mvc.perform(as(bob, get("/api/applications/" + id + "/history"))).andExpect(status().isNotFound());
    }

    @Test
    void importsEmailChangesOnlyAfterConfirmationAndOnlyOnce() throws Exception {
        long id = create(alice, "Acme", "SENT", null);
        String known = """
                {"ref": 1, "company": "ACME", "position": "Developpeur Java H/F", "status": "REJECTED",
                 "eventOn": "2026-12-20", "notes": "Refus"}""";
        String unknown = """
                {"ref": 2, "company": "Globex", "position": "Dev", "source": "INDEED", "status": "SENT",
                 "appliedOn": "2026-12-13", "eventOn": "2026-12-13"}""";
        String file = "{\"origin\": \"EMAIL\", \"changes\": [%s, %s]}".formatted(known, unknown);

        mvc.perform(as(alice, json(post("/api/email-import/preview"), file)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("UPDATE"))
                .andExpect(jsonPath("$[0].targetId").value(id))
                .andExpect(jsonPath("$[0].candidates[0].changes[0].newValue").value("REJECTED"))
                .andExpect(jsonPath("$[1].action").value("CREATE"));
        mvc.perform(as(alice, get("/api/applications"))).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("SENT"));

        String decisions = "{\"decisions\": [{\"change\": %s, \"applicationId\": %d}, {\"change\": %s}]}"
                .formatted(known, id, unknown);
        mvc.perform(as(alice, json(post("/api/email-import"), decisions)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.updated").value(1));
        mvc.perform(as(alice, get("/api/applications/" + id + "/history")))
                .andExpect(jsonPath("$[0].origin").value("EMAIL"));

        mvc.perform(as(alice, json(post("/api/email-import/preview"), file)))
                .andExpect(jsonPath("$[0].action").value("UP_TO_DATE"))
                .andExpect(jsonPath("$[1].action").value("UP_TO_DATE"));
        mvc.perform(as(alice, json(post("/api/email-import"), decisions)))
                .andExpect(jsonPath("$.unchanged").value(2));
        mvc.perform(as(alice, get("/api/applications"))).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void rejectsInvalidImportsAndOtherUsersApplications() throws Exception {
        long id = create(alice, "Acme", "SENT", null);
        String bob = register("bob@example.com");
        String change = """
                {"ref": 1, "company": "Acme", "position": "Dev", "status": "REJECTED", "eventOn": "2026-12-20"}""";
        mvc.perform(as(bob, json(post("/api/email-import"),
                        "{\"decisions\": [{\"change\": %s, \"applicationId\": %d}]}".formatted(change, id))))
                .andExpect(status().isNotFound());
        mvc.perform(as(alice, json(post("/api/email-import/preview"),
                        "{\"origin\": \"EMAIL\", \"changes\": [{\"ref\": 1, \"position\": \"Dev\"}]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['changes[0].company']").exists());
        mvc.perform(as(alice, json(post("/api/email-import/preview"), "{\"origin\": \"EMAIL\", \"changes\": [null]}")))
                .andExpect(status().isBadRequest());
    }

    private void createSent(String company, String status, String appliedOn) throws Exception {
        String body = """
                {"company": "%s", "position": "Dev", "status": "%s", "appliedOn": "%s", "source": "LINKEDIN"}
                """.formatted(company, status, appliedOn);
        mvc.perform(as(alice, json(post("/api/applications"), body))).andExpect(status().isCreated());
    }

    private static MockHttpServletRequestBuilder export(String from, String to) {
        return get("/api/applications/export").param("from", from).param("to", to);
    }

    private String register(String email) throws Exception {
        String response = mvc.perform(json(post("/api/auth/register"), credentials(email, "motdepasse")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private long create(String token, String company, String status, LocalDate followUpOn) throws Exception {
        String response = mvc.perform(
                        as(token, json(post("/api/applications"), application(company, status, followUpOn))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(response, "$.id").longValue();
    }

    private static String credentials(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
    }

    private static String application(String company, String status, LocalDate followUpOn) {
        return """
                {"company": "%s", "position": "Développeur Java", "location": "", "status": "%s", "followUpOn": %s}
                """.formatted(company, status, followUpOn == null ? "null" : "\"" + followUpOn + "\"");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }
}
