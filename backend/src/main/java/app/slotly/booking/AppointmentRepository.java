package app.slotly.booking;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    // Chevauchement avec [from, to] : le rendez-vous commence avant "to" et finit après "from".
    List<Appointment> findByStaffIdAndStartAtBeforeAndEndAtAfter(UUID staffId, Instant to, Instant from);
}
