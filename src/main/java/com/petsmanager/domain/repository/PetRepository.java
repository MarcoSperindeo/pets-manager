package com.petsmanager.domain.repository;

import com.petsmanager.application.pagination.PageCollector;
import com.petsmanager.domain.entity.Pet;
import com.petsmanager.domain.enums.Species;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port for the Pet domain.
 * Infrastructure implementations must not leak into the domain.
 */
public interface PetRepository {

    Pet save(Pet pet);

    Optional<Pet> findById(UUID id);

    /**
     * Returns up to {@code limit} pets in LIFO order (newest first), applying all
     * non-null filters. If {@code startingAfter} is provided, only pets whose id is
     * strictly less than the cursor are returned, enabling forward cursor pagination.
     *
     * <p>Callers should pass {@code sanitizedLimit + 1} so that the
     * {@link PageCollector} can
     * determine whether a next page exists.</p>
     */
    List<Pet> findAll(String name, Species species, Integer age, String ownerName,
                      UUID startingAfter, int limit);

    void softDeleteById(UUID id);
}
