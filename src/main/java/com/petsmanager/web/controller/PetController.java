package com.petsmanager.web.controller;

import com.petsmanager.application.dto.CreatePetRequestDTO;
import com.petsmanager.application.dto.PetResponseDTO;
import com.petsmanager.application.dto.UpdatePetRequestDTO;
import com.petsmanager.application.pagination.Page;
import com.petsmanager.application.service.PetCrudService;
import com.petsmanager.domain.enums.Species;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/pets")
@Tag(name = "Pets", description = "CRUD operations for Pet management")
public class PetController {

    private final PetCrudService petCrudService;

    public PetController(PetCrudService petCrudService) {
        this.petCrudService = petCrudService;
    }

    @Operation(summary = "Get a pet by ID",
            description = "Returns a single pet by its UUID v7 identifier. Returns 404 if not found or soft-deleted.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pet found",
                    content = @Content(schema = @Schema(implementation = PetResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Pet not found", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<PetResponseDTO> getPetById(
            @Parameter(description = "UUID v7 of the pet to retrieve",
                    example = "01900000-0000-7000-8000-000000000001")
            @PathVariable UUID id) {
        return ResponseEntity.ok(petCrudService.getPetById(id));
    }

    @Operation(summary = "Search pets (paginated)",
            description = "Returns a cursor-paginated list of active pets in LIFO order (newest first). "
                    + "Pass the `id` of the last item as `starting_after` to fetch the next page.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated list of matching pets",
                    content = @Content(schema = @Schema(implementation = Page.class)))
    })
    @GetMapping
    public ResponseEntity<Page<PetResponseDTO>> searchPets(
            @Parameter(description = "Filter by name (case-insensitive partial match)", example = "Buddy")
            @RequestParam(required = false) String name,
            @Parameter(description = "Filter by species (exact match)", example = "DOG")
            @RequestParam(required = false) Species species,
            @Parameter(description = "Filter by age (exact match)", example = "3")
            @RequestParam(required = false) Integer age,
            @Parameter(description = "Filter by owner name (case-insensitive partial match)", example = "John")
            @RequestParam(name = "owner_name", required = false) String ownerName,
            @Parameter(description = "Cursor: UUID v7 id of the last item from the previous page",
                    example = "01900000-0000-7000-8000-000000000001")
            @RequestParam(name = "starting_after", required = false) UUID startingAfter,
            @Parameter(description = "Number of items to return (1–50, default 20)", example = "20")
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                petCrudService.searchPets(name, species, age, ownerName, startingAfter, limit));
    }

    @Operation(summary = "Create a new pet",
            description = "Creates a new pet. Only 'name' is required. Returns 201 with the persisted pet including its UUID v7 id.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pet created",
                    content = @Content(schema = @Schema(implementation = PetResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content)
    })
    @PostMapping
    public ResponseEntity<PetResponseDTO> createPet(@Valid @RequestBody CreatePetRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(petCrudService.createPet(dto));
    }

    @Operation(summary = "Partially update a pet",
            description = "PATCH semantics — null fields are ignored. "
                    + "The 'version' field is required for optimistic locking.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pet updated",
                    content = @Content(schema = @Schema(implementation = PetResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "404", description = "Pet not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "Stale version (optimistic lock conflict)", content = @Content)
    })
    @PatchMapping("/{id}")
    public ResponseEntity<PetResponseDTO> updatePet(
            @Parameter(description = "UUID v7 of the pet to update",
                    example = "01900000-0000-7000-8000-000000000001")
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePetRequestDTO dto) {
        return ResponseEntity.ok(petCrudService.updatePet(id, dto));
    }

    @Operation(summary = "Soft-delete a pet",
            description = "Logically deletes the pet by setting deletedAt. Excluded from all subsequent queries.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pet deleted", content = @Content),
            @ApiResponse(responseCode = "404", description = "Pet not found", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePet(
            @Parameter(description = "UUID v7 of the pet to delete",
                    example = "01900000-0000-7000-8000-000000000001")
            @PathVariable UUID id) {
        petCrudService.deletePet(id);
        return ResponseEntity.noContent().build();
    }
}
