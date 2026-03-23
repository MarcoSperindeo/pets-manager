package com.petsmanager.infrastructure.repository;

import com.petsmanager.domain.entity.Pet;
import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.PetNotFoundException;
import com.petsmanager.domain.repository.PetRepository;
import com.petsmanager.infrastructure.persistence.mapper.PetPersistenceMapper;
import com.petsmanager.infrastructure.persistence.model.PetModel;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory mock adapter implementing the {@link PetRepository} port.
 *
 * <p>The internal store holds {@link PetModel} objects — the infrastructure
 * persistence model. Every method converts between {@link Pet} (domain) and
 * {@link PetModel} (infrastructure) via {@link PetPersistenceMapper}, so the
 * domain layer is never exposed to persistence concerns and the store can be
 * swapped for a real database adapter without touching domain or application code.</p>
 *
 * <p>Filtering in {@link #findAll} is applied at the entity level before hydration,
 * mirroring the SQL pattern of pushing predicates into the query rather than
 * filtering after loading domain objects.</p>
 */
@Repository
public class MockPetRepository implements PetRepository {

    private final ConcurrentHashMap<UUID, PetModel> store = new ConcurrentHashMap<>();
    private final PetPersistenceMapper persistenceMapper;

    public MockPetRepository(PetPersistenceMapper persistenceMapper) {
        this.persistenceMapper = persistenceMapper;
    }

    @Override
    public Pet save(Pet pet) {
        PetModel entity = persistenceMapper.toEntity(pet);
        store.put(entity.getId(), entity);
        return persistenceMapper.toDomain(entity);
    }

    @Override
    public Optional<Pet> findById(UUID id) {
        return Optional.ofNullable(store.get(id))
                .map(persistenceMapper::toDomain);
    }

    /**
     * Filters and sorts at the entity level (pre-hydration), then converts the
     * result set to domain objects — matching how a real DB adapter would behave
     * (predicates evaluated by the DB engine, domain objects built only from rows
     * that made it through).
     */
    @Override
    public List<Pet> findAll(String name, Species species, Integer age, String ownerName,
                             UUID startingAfter, int limit) {
        return store.values().stream()
                .filter(e -> e.getDeletedAt() == null || Instant.now().isBefore(e.getDeletedAt()))
                .filter(e -> startingAfter == null || e.getId().compareTo(startingAfter) < 0)
                .filter(e -> name == null || e.getName().toLowerCase().contains(name.toLowerCase()))
                .filter(e -> species == null || Objects.equals(e.getSpecies(), species))
                .filter(e -> age == null || Objects.equals(e.getAge(), age))
                .filter(e -> ownerName == null || (e.getOwnerName() != null
                        && e.getOwnerName().toLowerCase().contains(ownerName.toLowerCase())))
                .sorted(Comparator.comparing(PetModel::getId).reversed())
                .limit(limit)
                .map(persistenceMapper::toDomain)
                .toList();
    }

    @Override
    public void softDeleteById(UUID id) {
        store.compute(id, (k, entity) -> {
            if (entity == null) {
                throw new PetNotFoundException(id);
            }
            // Route the state change through the domain so business rules are applied
            Pet pet = persistenceMapper.toDomain(entity);
            pet.softDelete();
            return persistenceMapper.toEntity(pet);
        });
    }
}
