package app.slotly.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès à la table {@code service}. */
interface ServiceRepository extends JpaRepository<Service, UUID> {

    // @EntityGraph charge aussi les staffIds dans la même requête, au lieu
    // d'une requête supplémentaire par prestation (problème « N+1 »).
    @EntityGraph(attributePaths = "staffIds")
    List<Service> findByBusinessIdOrderByName(UUID businessId);

    // Les deux identifiants : une prestation d'un autre établissement est "introuvable".
    Optional<Service> findByIdAndBusinessId(UUID id, UUID businessId);
}
