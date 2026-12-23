package app.slotly.business;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import app.slotly.TestcontainersConfiguration;

/** Test d'intégration : requête HTTP simulée, contrôleur, service, repository et vrai PostgreSQL. */
@SpringBootTest(properties = { "spring.security.user.name=test", "spring.security.user.password=test" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class BusinessApiTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    String businessUrl;
    String staffUrl;

    @BeforeEach
    void setUp() throws Exception {
        businessUrl = "/api/businesses/" + create("/api/businesses", """
                {"name": "Salon Test", "slug": "salon-test"}""");
        staffUrl = businessUrl + "/staff/" + create(businessUrl + "/staff", """
                {"displayName": "Alice"}""");
    }

    @Test
    void refuseUneRequeteSansIdentifiants() throws Exception {
        mvc.perform(get("/api/businesses")).andExpect(status().isUnauthorized());
    }

    @Test
    void appliqueLesValeursParDefautALaCreation() throws Exception {
        send(get(businessUrl))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("Europe/Paris"))
                .andExpect(jsonPath("$.slotStepMinutes").value(15))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void modifieUnEtablissementEnGardantSonSlug() throws Exception {
        send(put(businessUrl), """
                {"name": "Nouveau nom", "slug": "salon-test", "slotStepMinutes": 30}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nouveau nom"))
                .andExpect(jsonPath("$.slotStepMinutes").value(30));
    }

    @Test
    void refuseUnSlugDejaUtilise() throws Exception {
        send(post("/api/businesses"), """
                {"name": "Autre", "slug": "salon-test"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \"\", \"slug\": \"ok\"}",
            "{\"name\": \"Salon\", \"slug\": \"Pas Valide\"}",
            "{\"name\": \"Salon\", \"slug\": \"ok\", \"timeZone\": \"Mars/Olympus\"}",
            "{\"name\": \"Salon\", \"slug\": \"ok\", \"slotStepMinutes\": 0}" })
    void refuseUnEtablissementInvalide(String json) throws Exception {
        send(post("/api/businesses"), json).andExpect(status().isBadRequest());
    }

    @Test
    void nommeLeFuseauHoraireInvalide() throws Exception {
        send(post("/api/businesses"), """
                {"name": "Salon", "slug": "ok", "timeZone": "Mars/Olympus"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.timeZone").exists());
    }

    @Test
    void supprimeUnEtablissement() throws Exception {
        send(delete(businessUrl)).andExpect(status().isNoContent());
        send(get(businessUrl)).andExpect(status().isNotFound());
    }

    @Test
    void listeEtModifieLesCollaborateurs() throws Exception {
        send(put(staffUrl), """
                {"displayName": "Alice B.", "color": "#FF0000", "active": false}""")
                .andExpect(status().isOk());

        send(get(businessUrl + "/staff"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].displayName").value("Alice B."))
                .andExpect(jsonPath("$[0].color").value("#FF0000"))
                .andExpect(jsonPath("$[0].active").value(false));
    }

    @Test
    void neTrouvePasUnCollaborateurViaUnAutreEtablissement() throws Exception {
        String otherId = create("/api/businesses", """
                {"name": "Autre", "slug": "autre"}""");

        send(get(staffUrl.replace(businessUrl, "/api/businesses/" + otherId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void refuseDeSupprimerUnCollaborateurAvecDesRendezVous() throws Exception {
        UUID businessId = UUID.fromString(lastSegment(businessUrl));
        UUID staffId = UUID.fromString(lastSegment(staffUrl));
        UUID serviceId = jdbc.queryForObject(
                "INSERT INTO service (business_id, name, duration_minutes) VALUES (?, 'Coupe', 30) RETURNING id",
                UUID.class, businessId);
        UUID customerId = jdbc.queryForObject("""
                INSERT INTO customer (business_id, first_name, last_name, phone)
                VALUES (?, 'Jean', 'Dupont', '0600000000') RETURNING id""", UUID.class, businessId);
        jdbc.update("""
                INSERT INTO appointment (business_id, staff_id, service_id, customer_id, start_at, end_at, price)
                VALUES (?, ?, ?, ?, '2027-01-10T10:00:00Z', '2027-01-10T10:30:00Z', 25)""",
                businessId, staffId, serviceId, customerId);

        send(delete(staffUrl)).andExpect(status().isConflict());
    }

    @Test
    void gereLesHorairesDUnCollaborateur() throws Exception {
        String hoursUrl = staffUrl + "/working-hours";
        create(hoursUrl, """
                {"dayOfWeek": "TUESDAY", "startTime": "09:00", "endTime": "12:00"}""");
        String mondayId = create(hoursUrl, """
                {"dayOfWeek": "MONDAY", "startTime": "14:00", "endTime": "19:00"}""");

        send(get(hoursUrl))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"));

        send(post(hoursUrl), """
                {"dayOfWeek": "MONDAY", "startTime": "18:00", "endTime": "20:00"}""")
                .andExpect(status().isConflict());
        send(post(hoursUrl), """
                {"dayOfWeek": "FRIDAY", "startTime": "12:00", "endTime": "09:00"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.endTime").value("l'heure de fin doit être après l'heure de début"));

        send(delete(hoursUrl + "/" + mondayId)).andExpect(status().isNoContent());
        send(get(hoursUrl)).andExpect(jsonPath("$", hasSize(1)));
    }

    private String create(String url, String json) throws Exception {
        String body = send(post(url), json)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(httpBasic("test", "test")));
    }

    private static String lastSegment(String url) {
        return url.substring(url.lastIndexOf('/') + 1);
    }
}
