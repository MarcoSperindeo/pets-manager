package com.petsmanager.domain.entity;

import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.VersionMismatchException;
import com.petsmanager.domain.id.UUIDv7Generator;

import java.time.Instant;
import java.util.UUID;

/**
 * Rich domain entity representing a Pet.
 * Encapsulates all state transitions and business rules.
 * <p>
 * The {@code id} is a time-ordered UUID v7, assigned at creation time,
 * enabling natural LIFO ordering via {@link UUID#compareTo(UUID)}.
 */
public class Pet {

    private final UUID id;
    private String name;
    private Species species;
    private Integer age;
    private String ownerName;
    private final Instant createdAt;
    private Instant updatedAt;
    private Long version;
    private Instant deletedAt;

    /**
     * Used by {@link #create} — generates a fresh UUID v7 and timestamps.
     */
    private Pet(String name, Species species, Integer age, String ownerName) {
        this.id = UUIDv7Generator.generate();
        this.name = name;
        this.species = species;
        this.age = age;
        this.ownerName = ownerName;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
        this.version = 0L;
        this.deletedAt = null;
    }

    /**
     * Used by {@link Builder#build()} — restores all fields exactly as stored.
     */
    private Pet(UUID id, String name, Species species, Integer age, String ownerName,
                Instant createdAt, Instant updatedAt, Long version, Instant deletedAt) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.age = age;
        this.ownerName = ownerName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
        this.deletedAt = deletedAt;
    }

    /**
     * Factory method for a brand-new Pet.
     * Generates a UUID v7 id and sets {@code createdAt}/{@code updatedAt} to now.
     */
    public static Pet create(String name, Species species, Integer age, String ownerName) {
        return new Pet(name, species, age, ownerName);
    }

    /**
     * Factory method for rebuilding a Pet from its persisted state.
     * All field values are taken as-is — no new id or timestamp is generated.
     * Called exclusively by the persistence mapper in the infrastructure layer.
     */
    public static Pet reconstitute(UUID id, String name, Species species, Integer age,
                                   String ownerName, Instant createdAt, Instant updatedAt,
                                   Long version, Instant deletedAt) {
        return Pet.builder()
                .id(id).name(name).species(species).age(age).ownerName(ownerName)
                .createdAt(createdAt).updatedAt(updatedAt).version(version).deletedAt(deletedAt)
                .build();
    }

    /**
     * Returns a new {@link Builder} for reconstructing a Pet from persisted state.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns true if this pet has been logically deleted and the deletion time
     * is in the past (i.e. {@code deletedAt <= now}).
     *
     * <p>A pet with a {@code deletedAt} set to a future instant is scheduled for
     * deletion but is not yet considered deleted.</p>
     */
    public boolean isDeleted() {
        return deletedAt != null && !Instant.now().isBefore(deletedAt);
    }

    /**
     * Marks this pet as logically deleted effective immediately.
     */
    public void softDelete() {
        this.deletedAt = Instant.now();
        this.updatedAt = this.deletedAt;
    }

    /**
     * Schedules this pet for logical deletion at the given instant.
     * If {@code scheduledAt} is in the past, the pet becomes deleted immediately.
     *
     * @param scheduledAt the instant at which the deletion becomes effective; must not be null
     * @throws IllegalArgumentException if {@code scheduledAt} is null
     */
    public void scheduleDeletion(Instant scheduledAt) {
        if (scheduledAt == null) {
            throw new IllegalArgumentException("scheduledAt must not be null");
        }
        this.deletedAt = scheduledAt;
        this.updatedAt = Instant.now();
    }

    /**
     * Applies a partial update to this pet (PATCH semantics).
     * Validates the expected version to prevent lost updates (optimistic locking).
     * Null fields are treated as "no change".
     *
     * @throws VersionMismatchException if expectedVersion does not match the current version
     */
    public void updateDetails(String name, Species species, Integer age, String ownerName, Long expectedVersion) {
        if (!this.version.equals(expectedVersion)) {
            throw new VersionMismatchException(expectedVersion, this.version);
        }
        if (name != null) this.name = name;
        if (species != null) this.species = species;
        if (age != null) this.age = age;
        if (ownerName != null) this.ownerName = ownerName;
        this.version++;
        this.updatedAt = Instant.now();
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

    @Override
    public String toString() {
        String speciesLabel = switch (species) {
            case DOG -> "Dog";
            case CAT -> "Cat";
            case RABBIT -> "Rabbit";
            case BIRD -> "Bird";
            case FISH -> "Fish";
            case OTHER -> "Other animal";
            case null -> "Unknown animal";
        };
        return speciesLabel + " '" + name + "'"
                + " (id=" + id
                + ", age=" + age
                + ", owner=" + ownerName
                + ", version=" + version + ")";
    }


    /**
     * Builder for reconstructing a {@link Pet} from persisted state.
     * Use {@link Pet#create} for brand-new pets instead.
     */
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

        public Pet build() {
            return new Pet(id, name, species, age, ownerName,
                    createdAt, updatedAt, version, deletedAt);
        }
    }
}
