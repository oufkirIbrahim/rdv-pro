package app.slotly.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.TestcontainersConfiguration;

/**
 * Vérifie, sur un vrai PostgreSQL 16 (Testcontainers), que la migration V1 protège
 * contre la double réservation. Chaque test tourne dans une transaction annulée à la fin
 * (@Transactional) : la base reste propre entre les tests.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AppointmentSchemaTests {

	@Autowired
	JdbcTemplate jdbc;

	UUID businessId;
	UUID staffId;
	UUID serviceId;
	UUID customerId;

	@BeforeEach
	void setUp() {
		businessId = insert("INSERT INTO business (name, slug) VALUES ('Salon Test', 'salon-test') RETURNING id");
		staffId = insert("INSERT INTO staff (business_id, display_name) VALUES (?, 'Alice') RETURNING id", businessId);
		serviceId = insert("INSERT INTO service (business_id, name, duration_minutes, price) VALUES (?, 'Coupe', 30, 25) RETURNING id", businessId);
		customerId = insert("INSERT INTO customer (business_id, first_name, last_name, email) VALUES (?, 'Jean', 'Dupont', 'jean@example.com') RETURNING id", businessId);
	}

	@Test
	void refuseDeuxRendezVousQuiSeChevauchentPourLeMemeCollaborateur() {
		book("2027-01-10T10:00:00Z", "2027-01-10T10:30:00Z", "confirmed");

		assertThatThrownBy(() -> book("2027-01-10T10:15:00Z", "2027-01-10T10:45:00Z", "pending"))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("ex_appointment_no_overlap");
	}

	@Test
	void accepteDeuxRendezVousQuiSeTouchent() {
		book("2027-01-10T10:00:00Z", "2027-01-10T10:30:00Z", "confirmed");
		book("2027-01-10T10:30:00Z", "2027-01-10T11:00:00Z", "confirmed");

		assertThat(countAppointments()).isEqualTo(2);
	}

	@Test
	void unRendezVousAnnuleLibereLeCreneau() {
		book("2027-01-10T10:00:00Z", "2027-01-10T10:30:00Z", "cancelled");
		book("2027-01-10T10:00:00Z", "2027-01-10T10:30:00Z", "confirmed");

		assertThat(countAppointments()).isEqualTo(2);
	}

	@Test
	void refuseUnCollaborateurDUnAutreEtablissement() {
		UUID otherBusiness = insert("INSERT INTO business (name, slug) VALUES ('Autre', 'autre') RETURNING id");
		UUID otherStaff = insert("INSERT INTO staff (business_id, display_name) VALUES (?, 'Bob') RETURNING id", otherBusiness);

		assertThatThrownBy(() -> jdbc.update("""
				INSERT INTO appointment (business_id, staff_id, service_id, customer_id, start_at, end_at, price)
				VALUES (?, ?, ?, ?, '2027-01-10T10:00:00Z', '2027-01-10T10:30:00Z', 25)
				""", businessId, otherStaff, serviceId, customerId))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("fk_appointment_staff");
	}

	private void book(String start, String end, String status) {
		jdbc.update("""
				INSERT INTO appointment (business_id, staff_id, service_id, customer_id, start_at, end_at, status, price)
				VALUES (?, ?, ?, ?, ?::timestamptz, ?::timestamptz, ?, 25)
				""", businessId, staffId, serviceId, customerId, start, end, status);
	}

	private long countAppointments() {
		return jdbc.queryForObject("SELECT count(*) FROM appointment", Long.class);
	}

	private UUID insert(String sql, Object... args) {
		return jdbc.queryForObject(sql, UUID.class, args);
	}

}
