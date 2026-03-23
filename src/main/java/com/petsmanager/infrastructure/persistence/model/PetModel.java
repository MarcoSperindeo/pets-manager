package com.petsmanager.infrastructure.persistence.model;

import com.petsmanager.domain.enums.Species;

import java.time.Instant;
import java.util.UUID;

/**
 * Infrastructure persistence model for a Pet.
 *
 * <p>This class is owned entirely by the infrastructure layer and must never be
 * exposed to the domain or application layers. It is the only class that should
 * carry database-specific annotations. In a real relational database setup it would
 * be annotated with DAO-specific annotations.
 *
 * <p>Translation between the two representations is performed exclusively by
 * {@link com.petsmanager.infrastructure.persistence.mapper.PetPersistenceMapper}.</p>
 */
public class PetModel {

    private final UUID id;
    private final String name;
    private final Species species;
    private final Integer age;
    private final String ownerName;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Long version;
    private final Instant deletedAt;

    private PetModel(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.species = builder.species;
        this.age = builder.age;
        this.ownerName = builder.ownerName;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
        this.version = builder.version;
        this.deletedAt = builder.deletedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public Integer getAge() {
        return age;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public static final class Builder {

        private UUID id;
        private String name;
        private Species species;
        private Integer age;
        private String ownerName;
        private Instant createdAt;
        private Instant updatedAt;
        private Long version;
        private Instant deletedAt;

        private Builder() {
        }

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder species(Species species) {
            this.species = species;
            return this;
        }

        public Builder age(Integer age) {
            this.age = age;
            return this;
        }

        public Builder ownerName(String ownerName) {
            this.ownerName = ownerName;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder version(Long version) {
            this.version = version;
            return this;
        }

        public Builder deletedAt(Instant deletedAt) {
            this.deletedAt = deletedAt;
            return this;
        }

        public PetModel build() {
            return new PetModel(this);
        }
    }
}
