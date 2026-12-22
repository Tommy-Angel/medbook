package ma.upf.info5.medbook.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.upf.info5.medbook.PostgresContainerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'integration de l'API complete : MockMvc + vraie base PostgreSQL (Testcontainers).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
@ActiveProfiles("test")
class RendezVousApiIT {

    // lundi 7 janvier 2030, assez loin pour rester dans le futur
    private static final String LUNDI = "2030-01-07";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcTemplate jdbc;

    private long medecinId;
    private long patientId;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.execute("TRUNCATE rendez_vous, medecin, patient, specialite RESTART IDENTITY CASCADE");
        long specialiteId = id(envoyer(post("/api/specialites"), """
                {"code": "cardio", "libelle": "Cardiologie"}""").andExpect(status().isCreated()));
        medecinId = id(envoyer(post("/api/medecins"), """
                {"nom": "Alaoui", "prenom": "Karim", "email": "k.alaoui@medbook.ma",
                 "telephone": "0612345678", "specialiteId": %d}""".formatted(specialiteId))
                .andExpect(status().isCreated()));
        patientId = id(envoyer(post("/api/patients"), """
                {"nom": "Bennani", "prenom": "Salma", "cin": "CD123456", "email": "salma@mail.com",
                 "telephone": "0698765432", "dateNaissance": "1998-04-12"}""").andExpect(status().isCreated()));
    }

    @Test
    void scenarioCompletReservationReportAnnulation() throws Exception {
        long rdvId = id(reserver(LUNDI + "T09:00:00", 30)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIE"))
                .andExpect(jsonPath("$.fin", startsWith(LUNDI + "T09:30")))
                .andExpect(jsonPath("$.specialite").value("CARDIO")));

        envoyer(patch("/api/rendez-vous/" + rdvId + "/report"), """
                {"nouvelleDateHeure": "%sT11:00:00"}""".formatted(LUNDI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateHeure", startsWith(LUNDI + "T11:00")));

        mvc.perform(get("/api/medecins/" + medecinId + "/planning").param("date", LUNDI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreRendezVous").value(1))
                .andExpect(jsonPath("$.rendezVous[0].patient").value("Salma Bennani"));

        envoyer(patch("/api/rendez-vous/" + rdvId + "/annulation"), """
                {"motif": "Empechement du patient"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULE"));

        // le creneau libere peut etre repris
        reserver(LUNDI + "T11:00:00", 30).andExpect(status().isCreated());
    }

    @Test
    void doubleReservationRenvoie409() throws Exception {
        reserver(LUNDI + "T10:00:00", 60).andExpect(status().isCreated());

        reserver(LUNDI + "T10:30:00", 30)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("10:00")));
    }

    @Test
    void reservationLeDimancheRenvoie400() throws Exception {
        reserver("2030-01-06T10:00:00", 30)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ferme")));
    }

    @Test
    void validationDesChamps() throws Exception {
        envoyer(post("/api/patients"), """
                {"nom": "", "prenom": "Ali", "cin": "123", "email": "pas-un-email", "dateNaissance": "2999-01-01"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.nom").exists())
                .andExpect(jsonPath("$.details.cin").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.dateNaissance").exists());
    }

    @Test
    void cinEnDoubleRenvoie409() throws Exception {
        envoyer(post("/api/patients"), """
                {"nom": "Autre", "prenom": "Personne", "cin": "cd123456", "email": "autre@mail.com",
                 "dateNaissance": "1990-01-01"}""")
                .andExpect(status().isConflict());
    }

    @Test
    void ressourceInconnueRenvoie404() throws Exception {
        mvc.perform(get("/api/rendez-vous/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.path").value("/api/rendez-vous/9999"));
        mvc.perform(get("/api/medecins/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void filtresSurLesRendezVous() throws Exception {
        reserver(LUNDI + "T09:00:00", 30).andExpect(status().isCreated());
        reserver(LUNDI + "T14:00:00", 30).andExpect(status().isCreated());

        mvc.perform(get("/api/rendez-vous").param("specialite", "cardio").param("date", LUNDI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/rendez-vous").param("specialite", "DERMA"))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/medecins").param("specialite", "CARDIO").param("nom", "ala"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void crudPatientEtProtectionDesSuppressions() throws Exception {
        envoyer(put("/api/patients/" + patientId), """
                {"nom": "Bennani", "prenom": "Salma", "cin": "CD123456", "email": "salma.b@mail.com",
                 "dateNaissance": "1998-04-12"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("salma.b@mail.com"));

        reserver(LUNDI + "T09:00:00", 30).andExpect(status().isCreated());

        mvc.perform(delete("/api/patients/" + patientId)).andExpect(status().isConflict());
        mvc.perform(delete("/api/medecins/" + medecinId)).andExpect(status().isConflict());
    }

    @Test
    void actuatorHealthEstUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    private ResultActions reserver(String dateHeure, int duree) throws Exception {
        return envoyer(post("/api/rendez-vous"), """
                {"medecinId": %d, "patientId": %d, "dateHeure": "%s", "dureeMinutes": %d, "motif": "Consultation"}"""
                .formatted(medecinId, patientId, dateHeure, duree));
    }

    private ResultActions envoyer(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String body) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long id(ResultActions res) throws Exception {
        JsonNode node = json.readTree(res.andReturn().getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
