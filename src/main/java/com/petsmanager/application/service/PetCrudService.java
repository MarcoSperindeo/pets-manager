package com.petsmanager.application.service;

import com.petsmanager.application.dto.CreatePetRequestDTO;
import com.petsmanager.application.dto.PetResponseDTO;
import com.petsmanager.application.dto.UpdatePetRequestDTO;
import com.petsmanager.application.pagination.Page;
import com.petsmanager.domain.enums.Species;

import java.util.UUID;

/**
 * Application service interface for Pet CRUD operations.
 * Decouples the web layer from business logic.
 */
public interface PetCrudService {

    PetResponseDTO getPetById(UUID id);

    Page<PetResponseDTO> searchPets(String name, Species species, Integer age, String ownerName,
                                    UUID startingAfter, Integer limit);

    PetResponseDTO createPet(CreatePetRequestDTO dto);

    PetResponseDTO updatePet(UUID id, UpdatePetRequestDTO dto);

    void deletePet(UUID id);
}
