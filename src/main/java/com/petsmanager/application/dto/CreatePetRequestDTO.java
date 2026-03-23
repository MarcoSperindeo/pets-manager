package com.petsmanager.application.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.petsmanager.domain.enums.Species;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request payload for creating a new Pet")
public class CreatePetRequestDTO {

    @NotBlank(message = "Name is required")
    @Schema(description = "Name of the pet", example = "Buddy", requiredMode = Schema.RequiredMode.REQUIRED)
    private final String name;

    @Schema(description = "Species of the pet", example = "DOG")
    private final Species species;

    @Min(value = 0, message = "Age must be zero or positive")
    @Schema(description = "Age of the pet in years (must be >= 0)", example = "3")
    private final Integer age;

    @Schema(description = "Name of the pet owner", example = "John Doe")
    private final String ownerName;

    @JsonCreator
    public CreatePetRequestDTO(
            @JsonProperty("name") String name,
            @JsonProperty("species") Species species,
            @JsonProperty("age") Integer age,
            @JsonProperty("ownerName") String ownerName) {
        this.name = name;
        this.species = species;
        this.age = age;
        this.ownerName = ownerName;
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
}
