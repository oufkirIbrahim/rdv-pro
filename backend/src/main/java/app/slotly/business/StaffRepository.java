package app.slotly.business;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface StaffRepository extends JpaRepository<Staff, UUID> {

    List<Staff> findByBusinessIdOrderByDisplayName(UUID businessId);

    // On cherche toujours avec les deux identifiants : un collaborateur d'un autre
    // établissement est "introuvable", même si son id est correct.
    Optional<Staff> findByIdAndBusinessId(UUID id, UUID businessId);

    long countByIdInAndBusinessId(Collection<UUID> ids, UUID businessId);
}
