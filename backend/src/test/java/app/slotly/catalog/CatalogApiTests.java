package app.slotly.catalog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import app.slotly.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;

/** Test d'intégration des prestations, de la requête HTTP au vrai PostgreSQL. */
@SpringBootTest(properties = { "spring.security.user.name=test", "spring.security.user.password=test" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class CatalogApiTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    EntityManager entityManager;

    String businessUrl;
    String servicesUrl;
    String aliceId;

    @BeforeEach
    void setUp() throws Exception {
        businessUrl = "/api/businesses/" + create("/api/businesses", """
                {"name": "Salon Test", "slug": "salon-test"}""");
        servicesUrl = businessUrl + "/services";
        aliceId = create(businessUrl + "/staff", """
                {"displayName": "Alice"}""");
    }

    @Test
    void appliqueLesValeursParDefautALaCreation() throws Exception {
        String url = servicesUrl + "/" + create(servicesUrl, """
                {"name": "Coupe", "durationMinutes": 30, "price": 25.50}""");

        send(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Coupe"))
                .andExpect(jsonPath("$.price").value(25.50))
                .andExpect(jsonPath("$.bufferBeforeMinutes").value(0))
                .andExpect(jsonPath("$.bufferAfterMinutes").value(0))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.staffIds", empty()))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void gardeLesChampsFacultatifsAbsentsALaModification() throws Exception {
        String url = servicesUrl + "/" + createWithAlice();

        send(put(url), """
                {"name": "Coupe longue", "durationMinutes": 45, "price": 35}""")
                .andExpect(status().isOk());

        send(get(url))
                .andExpect(jsonPath("$.name").value("Coupe longue"))
                .andExpect(jsonPath("$.durationMinutes").value(45))
                .andExpect(jsonPath("$.bufferAfterMinutes").value(10))
                .andExpect(jsonPath("$.staffIds", contains(aliceId)));
    }

    @Test
    void remplaceLesCollaborateurs() throws Exception {
        String url = servicesUrl + "/" + createWithAlice();
        String bobId = create(businessUrl + "/staff", """
                {"displayName": "Bob"}""");

        send(put(url), """
                {"name": "Coupe", "durationMinutes": 30, "price": 25, "staffIds": ["%s"]}""".formatted(bobId))
                .andExpect(status().isOk());
        send(get(url)).andExpect(jsonPath("$.staffIds", contains(bobId)));

        send(put(url), """
                {"name": "Coupe", "durationMinutes": 30, "price": 25, "staffIds": []}""")
                .andExpect(status().isOk());
        send(get(url)).andExpect(jsonPath("$.staffIds", empty()));
    }

    @Test
    void refuseUnCollaborateurDUnAutreEtablissement() throws Exception {
        String otherServicesUrl = "/api/businesses/" + createOtherBusiness() + "/services";

        send(post(otherServicesUrl), """
                {"name": "Coupe", "durationMinutes": 30, "price": 25, "staffIds": ["%s"]}""".formatted(aliceId))
                .andExpect(status().isConflict());
        send(get(otherServicesUrl)).andExpect(jsonPath("$", empty()));
    }

    @Test
    void archiveAuLieuDeSupprimer() throws Exception {
        String url = servicesUrl + "/" + createWithAlice();

        send(delete(url)).andExpect(status().isNoContent());

        send(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        send(get(servicesUrl)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void listeParNom() throws Exception {
        create(servicesUrl, """
                {"name": "Massage", "durationMinutes": 60, "price": 70}""");
        createWithAlice();

        send(get(servicesUrl))
                .andExpect(jsonPath("$[*].name", contains("Coupe", "Massage")))
                .andExpect(jsonPath("$[0].staffIds", contains(aliceId)));
    }

    @Test
    void neTrouvePasUnePrestationViaUnAutreEtablissement() throws Exception {
        String serviceId = createWithAlice();

        send(get("/api/businesses/" + createOtherBusiness() + "/services/" + serviceId))
                .andExpect(status().isNotFound());
    }

    @Test
    void repond404SiLEtablissementNExistePas() throws Exception {
        String url = "/api/businesses/" + UUID.randomUUID() + "/services";

        send(get(url)).andExpect(status().isNotFound());
        send(post(url), """
                {"name": "Coupe", "durationMinutes": 30, "price": 25}""").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \" \", \"durationMinutes\": 30, \"price\": 25}",
            "{\"name\": \"Coupe\", \"price\": 25}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 0, \"price\": 25}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 30}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 30, \"price\": -1}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 30, \"price\": 25.555}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 30, \"price\": 25, \"bufferAfterMinutes\": -5}",
            "{\"name\": \"Coupe\", \"durationMinutes\": 30, \"price\": 25, \"staffIds\": [null]}" })
    void refuseUnePrestationInvalide(String json) throws Exception {
        send(post(servicesUrl), json).andExpect(status().isBadRequest());
    }

    @Test
    void nommeChaqueChampInvalide() throws Exception {
        send(post(servicesUrl).header("Accept-Language", "en"), """
                {"name": "Coupe", "durationMinutes": 0}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors.durationMinutes").value("doit être supérieur à 0"))
                .andExpect(jsonPath("$.errors.price").value("ne doit pas être nul"));
    }

    @Test
    void nommeLeChampDuMauvaisType() throws Exception {
        send(post(servicesUrl), """
                {"name": "Coupe", "durationMinutes": "abc", "price": 25}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.durationMinutes").value("valeur ou format invalide"));
        send(post(servicesUrl), """
                {"name": "Coupe", "durationMinutes": 30, "price": 25, "staffIds": ["abc"]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.staffIds").exists());
    }

    @Test
    void refuseUnJsonIllisible() throws Exception {
        send(post(servicesUrl), "{\"name\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Le corps de la requête est absent ou n'est pas un JSON valide"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    private String createWithAlice() throws Exception {
        return create(servicesUrl, """
                {"name": "Coupe", "durationMinutes": 30, "price": 25, "bufferAfterMinutes": 10,
                 "staffIds": ["%s"]}""".formatted(aliceId));
    }

    private String createOtherBusiness() throws Exception {
        return create("/api/businesses", """
                {"name": "Autre", "slug": "autre"}""");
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
        ResultActions result = mvc.perform(request.with(httpBasic("test", "test")));
        // Le test entier est une seule transaction : on vide le cache d'Hibernate pour que
        // la requête suivante relise vraiment la base.
        entityManager.flush();
        entityManager.clear();
        return result;
    }
}
