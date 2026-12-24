package app.slotly.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import app.slotly.business.Business;
import app.slotly.business.BusinessDirectory;
import app.slotly.business.WorkingHours;
import app.slotly.catalog.Service;
import app.slotly.catalog.ServiceDirectory;
import app.slotly.shared.ConflictException;
import lombok.RequiredArgsConstructor;

/** Rassemble les données d'une journée, puis laisse {@link SlotCalculator} calculer les créneaux. */
// Nom complet : ici, "Service" tout court désigne la prestation.
@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class AvailabilityService {

    private final BusinessDirectory businessDirectory;
    private final ServiceDirectory serviceDirectory;
    private final AppointmentRepository appointments;
    private final Clock clock;
    private final SlotCalculator calculator = new SlotCalculator();

    AvailabilityResponse find(UUID businessId, UUID serviceId, UUID staffId, LocalDate date) {
        Business business = businessDirectory.getBusiness(businessId);
        if (!businessDirectory.getStaff(businessId, staffId).isActive()) {
            throw new ConflictException("Ce collaborateur est désactivé");
        }
        Service service = serviceDirectory.getBookableService(businessId, serviceId, staffId);

        ZoneId zone = business.zoneId();
        List<TimeRange> busy = busyPeriods(staffId, date, zone);

        Instant now = clock.instant();
        Instant earliest = now.plus(Duration.ofMinutes(business.getMinBookingNoticeMinutes()));
        Instant latest = now.plus(Duration.ofDays(business.getMaxBookingHorizonDays()));

        List<OffsetDateTime> starts = businessDirectory.getWorkingHours(staffId, date.getDayOfWeek()).stream()
                .map(hours -> toTimeRange(hours, date, zone))
                // Une journée peut avoir plusieurs plages, ex. 9h-12h et 14h-19h.
                .flatMap(hours -> calculator.availableStarts(hours, busy,
                        Duration.ofMinutes(service.getDurationMinutes()),
                        Duration.ofMinutes(service.getBufferBeforeMinutes()),
                        Duration.ofMinutes(service.getBufferAfterMinutes()),
                        Duration.ofMinutes(business.getSlotStepMinutes())).stream())
                .filter(start -> !start.isBefore(earliest) && !start.isAfter(latest))
                .sorted()
                .map(start -> start.atZone(zone).toOffsetDateTime())
                .toList();

        return new AvailabilityResponse(date, zone.getId(), starts);
    }

    /** « 9h00 » ne devient un instant précis qu'avec une date et un fuseau : 8h00 UTC à Paris en hiver, 7h00 en été. */
    private static TimeRange toTimeRange(WorkingHours hours, LocalDate date, ZoneId zone) {
        return new TimeRange(
                date.atTime(hours.getStartTime()).atZone(zone).toInstant(),
                date.atTime(hours.getEndTime()).atZone(zone).toInstant());
    }

    /** Les absences et les rendez-vous actifs du collaborateur ce jour-là. */
    private List<TimeRange> busyPeriods(UUID staffId, LocalDate date, ZoneId zone) {
        // La journée locale, de minuit à minuit. Elle dure 23 ou 25 h les jours de changement d'heure.
        Instant dayStart = date.atStartOfDay(zone).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();

        List<TimeRange> busy = new ArrayList<>();
        businessDirectory.getTimeOff(staffId, dayStart, dayEnd)
                .forEach(timeOff -> busy.add(new TimeRange(timeOff.getStartAt(), timeOff.getEndAt())));

        List<Appointment> active = appointments
                .findByStaffIdAndStartAtBeforeAndEndAtAfter(staffId, dayEnd, dayStart).stream()
                .filter(appointment -> appointment.getStatus().blocksSlot())
                .toList();
        // Une seule requête pour toutes les prestations, au lieu d'une par rendez-vous.
        Map<UUID, Service> services = serviceDirectory
                .getServices(active.stream().map(Appointment::getServiceId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Service::getId, Function.identity()));
        active.forEach(appointment -> busy.add(withBuffers(appointment, services.get(appointment.getServiceId()))));
        return busy;
    }

    /** Le rendez-vous enregistré est celui que voit le client : on ajoute les tampons de sa prestation. */
    private static TimeRange withBuffers(Appointment appointment, Service service) {
        return new TimeRange(
                appointment.getStartAt().minus(Duration.ofMinutes(service.getBufferBeforeMinutes())),
                appointment.getEndAt().plus(Duration.ofMinutes(service.getBufferAfterMinutes())));
    }
}
