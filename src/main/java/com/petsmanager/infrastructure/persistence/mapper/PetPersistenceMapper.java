package com.petsmanager.infrastructure.persistence.mapper;

import com.petsmanager.domain.entity.Pet;
import com.petsmanager.infrastructure.persistence.model.PetModel;
import org.springframework.stereotype.Component;

/**
 * Translates between the domain entity {@link Pet} and the infrastructure
 * persistence model {@link PetModel}.
 *
 * <p>This is the only place in the codebase that is allowed to call
 * {@link Pet#reconstitute}, ensuring that the reconstruction of a domain object
 * from stored state is a deliberate, explicit act confined to the infrastructure
 * layer.</p>
 */
@Component
public class PetPersistenceMapper {

    /**
     * Converts a domain {@link Pet} to its persistence representation.
     * Called before writing to the store.
     */
    public PetModel toEntity(Pet pet) {
        return PetModel.builder()
                .id(pet.getId())
                .name(pet.getName())
                .species(pet.getSpecies())
                .age(pet.getAge())
                .ownerName(pet.getOwnerName())
                .createdAt(pet.getCreatedAt())
                .updatedAt(pet.getUpdatedAt())
                .version(pet.getVersion())
                .deletedAt(pet.getDeletedAt())
                .build();
    }

    /**
     * Reconstructs a domain {@link Pet} from its persisted {@link PetModel}.
     * Called after reading from the store.
     */
    public Pet toDomain(PetModel entity) {
        return Pet.reconstitute(
                entity.getId(),
                entity.getName(),
                entity.getSpecies(),
                entity.getAge(),
                entity.getOwnerName(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion(),
                entity.getDeletedAt()
        );
    }
}
