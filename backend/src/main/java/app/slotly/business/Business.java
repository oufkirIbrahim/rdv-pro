package app.slotly.business;

import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * L'établissement du professionnel (table {@code business}).
 */
@Entity
@Table(name = "business")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 100, unique = true)
    private String slug;

    private String address;

    @Column(length = 30)
    private String phone;

    @Column(length = 500)
    private String logoUrl;

    private String description;

    @Column(length = 50)
    private String category;

    /** Identifiant IANA du fuseau (ex. "Europe/Paris"). */
    @Column(nullable = false, length = 50)
    private String timeZone = "Europe/Paris";

    // Paramètres de réservation
    @Column(nullable = false)
    private int minBookingNoticeMinutes = 60;

    @Column(nullable = false)
    private int maxBookingHorizonDays = 90;

    @Column(nullable = false)
    private int slotStepMinutes = 15;

    @Column(nullable = false)
    private boolean manualConfirmation = false;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Business(String name, String slug) {
        this.name = name;
        this.slug = slug;
    }

    public ZoneId zoneId() {
        return ZoneId.of(timeZone);
    }
}
