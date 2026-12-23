package app.slotly.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un rendez-vous (table {@code appointment}).
 * <p>
 * Staff, Service et Customer appartiennent à d'autres modules : on ne garde que leurs
 * identifiants. Les FK composites de V1 garantissent qu'ils sont du même établissement.
 */
@Entity
@Table(name = "appointment")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID businessId;

    @Column(nullable = false)
    private UUID staffId;

    @Column(nullable = false)
    private UUID serviceId;

    @Column(nullable = false)
    private UUID customerId;

    @Column(nullable = false)
    private Instant startAt;

    @Column(nullable = false)
    private Instant endAt;

    @Convert(converter = AppointmentStatus.DbConverter.class)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.CONFIRMED;

    /** Prix figé au moment de la réservation. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Convert(converter = AppointmentSource.DbConverter.class)
    @Column(nullable = false, length = 20)
    private AppointmentSource source = AppointmentSource.ONLINE;

    /** Jeton secret du lien "gérer mon RDV" envoyé au client. */
    @Column(nullable = false, unique = true, updatable = false)
    private UUID manageToken = UUID.randomUUID();

    private String notes;

    /** Verrou optimiste : détecte deux modifications simultanées. */
    @Version
    @Column(nullable = false)
    private long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Appointment(UUID businessId, UUID staffId, UUID serviceId, UUID customerId,
            Instant startAt, Instant endAt, BigDecimal price) {
        this.businessId = businessId;
        this.staffId = staffId;
        this.serviceId = serviceId;
        this.customerId = customerId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.price = price;
    }
}
