package app.slotly.business;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface TimeOffRepository extends JpaRepository<TimeOff, UUID> {

    // Chevauchement avec [from, to] : l'absence commence avant "to" et finit après "from".
    List<TimeOff> findByStaffIdAndStartAtBeforeAndEndAtAfter(UUID staffId, Instant to, Instant from);
}
