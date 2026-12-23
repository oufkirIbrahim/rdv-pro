package app.slotly.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Une prestation proposée par un établissement (table {@code service}).
 * <p>
 * Attention : le nom entre en conflit avec l'annotation Spring {@code @Service} ;
 * dans les classes du module catalog, écrire {@code @org.springframework.stereotype.Service}.
 */
@Entity
@Table(name = "service")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Autre module (business) : référence par identifiant seulement.
    @Column(nullable = false)
    private UUID businessId;

    @Column(nullable = false, length = 150)
    private String name;

    private String description;

    @Column(nullable = false)
    private int durationMinutes;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(nullable = false)
    private int bufferBeforeMinutes = 0;

    @Column(nullable = false)
    private int bufferAfterMinutes = 0;

    @Column(nullable = false)
    private boolean active = true;

    /** Collaborateurs qui réalisent cette prestation (table de jointure {@code staff_service}). */
    @ElementCollection
    @CollectionTable(name = "staff_service", joinColumns = @JoinColumn(name = "service_id"))
    @Column(name = "staff_id", nullable = false)
    private Set<UUID> staffIds = new HashSet<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Service(UUID businessId, String name, int durationMinutes, BigDecimal price) {
        this.businessId = businessId;
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.price = price;
    }
}
