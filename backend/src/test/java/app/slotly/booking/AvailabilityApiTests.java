package app.slotly.booking;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;

/**
 * Test d'intégration des créneaux libres, de la requête HTTP au vrai PostgreSQL.
 * Alice travaille le lundi de 9h00 à 11h00, heure de Paris, et fait une coupe de 60 min.
 * Pour ces tests, on est toujours le mercredi 23 décembre 2026 à 9h00.
 */
@SpringBootTest(properties = { "spring.security.user.name=test", "spring.security.user.password=test" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class AvailabilityApiTests {

    static final String MONDAY = "2026-12-28";

    /** Remplace l'horloge de l'application par une heure fixe. */
    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-23T08:00:00Z"), ZoneOffset.UTC);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entityManager;

    UUID businessId;
    UUID aliceId;
    UUID serviceId;
    UUID customerId;

    @BeforeEach
    void setUp() {
        businessId = insert("INSERT INTO business (name, slug) VALUES ('Salon Test', 'salon-test') RETURNING id");
        aliceId = insert("INSERT INTO staff (business_id, display_name) VALUES (?, 'Alice') RETURNING id", businessId);
        serviceId = insertService("Coupe", 60, 0);
        jdbc.update("INSERT INTO staff_service (staff_id, service_id) VALUES (?, ?)", aliceId, serviceId);
        customerId = insert("INSERT INTO customer (business_id, first_name, last_name, email) VALUES (?, 'Jean', 'Dupont', 'jean@example.com') RETURNING id", businessId);
        work(1, "09:00", "11:00");
    }

    @Test
    void proposeLesHeuresLocalesEnHiver() throws Exception {
        search(MONDAY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(MONDAY))
                .andExpect(jsonPath("$.timeZone").value("Europe/Paris"))
                .andExpect(jsonPath("$.starts", contains(
                        "2026-12-28T09:00:00+01:00", "2026-12-28T09:15:00+01:00", "2026-12-28T09:30:00+01:00",
                        "2026-12-28T09:45:00+01:00", "2026-12-28T10:00:00+01:00")));
    }

    @Test
    void neufHeuresResteNeufHeuresEnEte() throws Exception {
        jdbc.update("UPDATE business SET max_booking_horizon_days = 365, slot_step_minutes = 60");

        search("2027-06-28").andExpect(jsonPath("$.starts", contains(
                "2027-06-28T09:00:00+02:00", "2027-06-28T10:00:00+02:00")));
    }

    @Test
    void utiliseLeFuseauDeLEtablissement() throws Exception {
        jdbc.update("UPDATE business SET time_zone = 'America/Montreal', slot_step_minutes = 60");

        search(MONDAY).andExpect(jsonPath("$.starts", contains(
                "2026-12-28T09:00:00-05:00", "2026-12-28T10:00:00-05:00")));
    }

    @Test
    void ajouteLesDeuxPlagesDansLOrdre() throws Exception {
        jdbc.update("DELETE FROM working_hours");
        work(1, "14:00", "15:00");
        work(1, "09:00", "10:00");

        search(MONDAY).andExpect(jsonPath("$.starts", contains(
                "2026-12-28T09:00:00+01:00", "2026-12-28T14:00:00+01:00")));
    }

    @Test
    void aucunCreneauUnJourNonTravaille() throws Exception {
        search("2026-12-29").andExpect(status().isOk()).andExpect(jsonPath("$.starts", empty()));
    }

    @Test
    void unRendezVousActifBloqueLeCreneau() throws Exception {
        // 9h00 UTC = 10h00 à Paris : il ne reste que le départ de 9h00.
        book(serviceId, "2026-12-28T09:00:00Z", "2026-12-28T10:00:00Z", "pending");

        search(MONDAY).andExpect(jsonPath("$.starts", contains("2026-12-28T09:00:00+01:00")));
    }

    @Test
    void unRendezVousAnnuleNeBloquePas() throws Exception {
        book(serviceId, "2026-12-28T08:00:00Z", "2026-12-28T10:00:00Z", "cancelled");

        search(MONDAY).andExpect(jsonPath("$.starts.length()").value(5));
    }

    @Test
    void compteLeTamponDuRendezVousExistant() throws Exception {
        // Couleur de 9h00 à 9h30, puis 20 min de nettoyage : libre à 9h50, premier départ à 10h00.
        UUID coloring = insertService("Couleur", 30, 20);
        book(coloring, "2026-12-28T08:00:00Z", "2026-12-28T08:30:00Z", "confirmed");

        search(MONDAY).andExpect(jsonPath("$.starts", contains("2026-12-28T10:00:00+01:00")));
    }

    @Test
    void uneAbsenceDePlusieursJoursBloqueLaJournee() throws Exception {
        jdbc.update("INSERT INTO time_off (staff_id, start_at, end_at) VALUES (?, '2026-12-26T00:00:00Z', '2027-01-02T00:00:00Z')", aliceId);

        search(MONDAY).andExpect(jsonPath("$.starts", empty()));
    }

    @Test
    void respecteLeDelaiMinimum() throws Exception {
        // Il est 9h00 : avec 1 h de délai, le premier départ possible aujourd'hui est 10h00.
        work(3, "09:00", "11:15");

        search("2026-12-23").andExpect(jsonPath("$.starts", contains(
                "2026-12-23T10:00:00+01:00", "2026-12-23T10:15:00+01:00")));
    }

    @Test
    void rienAuDelaDeLHorizon() throws Exception {
        jdbc.update("UPDATE business SET max_booking_horizon_days = 3");

        search(MONDAY).andExpect(jsonPath("$.starts", empty()));
    }

    @Test
    void refuseUnePrestationNonReservable() throws Exception {
        jdbc.update("UPDATE staff SET active = FALSE");
        search(MONDAY).andExpect(status().isConflict());

        jdbc.update("UPDATE staff SET active = TRUE");
        jdbc.update("UPDATE service SET active = FALSE");
        search(MONDAY).andExpect(status().isConflict());

        jdbc.update("UPDATE service SET active = TRUE");
        jdbc.update("DELETE FROM staff_service");
        search(MONDAY).andExpect(status().isConflict());
    }

    @Test
    void repond404SiUnIdentifiantEstInconnu() throws Exception {
        search(UUID.randomUUID(), serviceId, aliceId, MONDAY).andExpect(status().isNotFound());
        search(businessId, UUID.randomUUID(), aliceId, MONDAY).andExpect(status().isNotFound());
        search(businessId, serviceId, UUID.randomUUID(), MONDAY).andExpect(status().isNotFound());
    }

    @Test
    void refuseUneDateInvalide() throws Exception {
        search("28/12/2026").andExpect(status().isBadRequest());
    }

    private ResultActions search(String date) throws Exception {
        return search(businessId, serviceId, aliceId, date);
    }

    private ResultActions search(UUID business, UUID service, UUID staff, String date) throws Exception {
        // Les données changent en SQL direct : on vide le cache d'Hibernate pour relire la base.
        entityManager.clear();
        return mvc.perform(get("/api/businesses/{id}/availability", business)
                .param("serviceId", service.toString())
                .param("staffId", staff.toString())
                .param("date", date)
                .with(httpBasic("test", "test")));
    }

    private void work(int dayOfWeek, String start, String end) {
        jdbc.update("INSERT INTO working_hours (staff_id, day_of_week, start_time, end_time) VALUES (?, ?, ?::time, ?::time)",
                aliceId, dayOfWeek, start, end);
    }

    private void book(UUID service, String start, String end, String status) {
        jdbc.update("""
                INSERT INTO appointment (business_id, staff_id, service_id, customer_id, start_at, end_at, status, price)
                VALUES (?, ?, ?, ?, ?::timestamptz, ?::timestamptz, ?, 25)
                """, businessId, aliceId, service, customerId, start, end, status);
    }

    private UUID insertService(String name, int minutes, int bufferAfter) {
        return insert("INSERT INTO service (business_id, name, duration_minutes, buffer_after_minutes, price) VALUES (?, ?, ?, ?, 25) RETURNING id",
                businessId, name, minutes, bufferAfter);
    }

    private UUID insert(String sql, Object... args) {
        return jdbc.queryForObject(sql, UUID.class, args);
    }
}
