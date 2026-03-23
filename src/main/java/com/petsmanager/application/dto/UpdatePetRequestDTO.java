package com.petsmanager.application.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.petsmanager.domain.enums.Species;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request payload for partially updating a Pet (PATCH semantics — null fields are ignored)")
public class UpdatePetRequestDTO {

    @Schema(description = "Updated name of the pet", example = "Max")
    private final String name;

    @Schema(description = "Updated species of the pet", example = "CAT")
    private final Species species;

    @Min(value = 0, message = "Age must be zero or positive")
    @Schema(description = "Updated age of the pet in years (must be >= 0)", example = "5")
    private final Integer age;

    @Schema(description = "Updated name of the pet owner", example = "Jane Doe")
    private final String ownerName;

    @NotNull(message = "Version is required for optimistic locking")
    @Schema(description = "Current version of the pet record (required to prevent lost updates)",
            example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private final Long version;

    @JsonCreator
    public UpdatePetRequestDTO(
            @JsonProperty("name") String name,
            @JsonProperty("species") Species species,
            @JsonProperty("age") Integer age,
            @JsonProperty("ownerName") String ownerName,
            @JsonProperty("version") Long version) {
        this.name = name;
        this.species = species;
        this.age = age;
        this.ownerName = ownerName;
        this.version = version;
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

    public Long getVersion() {
        return version;
    }
}
