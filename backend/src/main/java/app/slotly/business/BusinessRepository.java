package app.slotly.business;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès à la table {@code business}. Spring Data génère l'implémentation au démarrage. */
interface BusinessRepository extends JpaRepository<Business, UUID> {

    // Le nom de la méthode suffit : Spring Data en déduit la requête SQL.
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);
}
