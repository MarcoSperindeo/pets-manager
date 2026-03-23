package com.petsmanager.application.dto;

import com.petsmanager.domain.enums.Species;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Schema(description = "Response payload representing a Pet")
public class PetResponseDTO {

    @Schema(description = "Unique time-ordered UUID v7 identifier of the pet",
            example = "01900000-0000-7000-8000-000000000001")
    private final UUID id;

    @Schema(description = "Name of the pet", example = "Buddy")
    private final String name;

    @Schema(description = "Species of the pet", example = "DOG")
    private final Species species;

    @Schema(description = "Age of the pet in years", example = "3")
    private final Integer age;

    @Schema(description = "Name of the pet owner", example = "John Doe")
    private final String ownerName;

    @Schema(description = "Timestamp when the pet record was created")
    private final Instant createdAt;

    @Schema(description = "Timestamp when the pet record was last updated")
    private final Instant updatedAt;

    @Schema(description = "Version for optimistic locking", example = "0")
    private final Long version;

    @Schema(description = "Timestamp when the pet was soft-deleted (null if active)")
    private final Instant deletedAt;

    private PetResponseDTO(Builder builder) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PetResponseDTO that)) return false;
        return Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && species == that.species
                && Objects.equals(age, that.age)
                && Objects.equals(ownerName, that.ownerName)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(updatedAt, that.updatedAt)
                && Objects.equals(version, that.version)
                && Objects.equals(deletedAt, that.deletedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, species, age, ownerName, createdAt, updatedAt, version, deletedAt);
    }

    // ------------------------------------------------------------------ Builder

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

        public PetResponseDTO build() {
            return new PetResponseDTO(this);
        }
    }
}
