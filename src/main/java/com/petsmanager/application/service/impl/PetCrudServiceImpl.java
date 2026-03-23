package com.petsmanager.application.service.impl;

import com.petsmanager.application.dto.CreatePetRequestDTO;
import com.petsmanager.application.dto.PetResponseDTO;
import com.petsmanager.application.dto.UpdatePetRequestDTO;
import com.petsmanager.application.pagination.Page;
import com.petsmanager.application.pagination.PageCollector;
import com.petsmanager.application.service.PetCrudService;
import com.petsmanager.application.utils.LimitUtils;
import com.petsmanager.domain.entity.Pet;
import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.PetNotFoundException;
import com.petsmanager.domain.repository.PetRepository;
import com.petsmanager.web.mapper.PetMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PetCrudServiceImpl implements PetCrudService {

    private final PetRepository petRepository;
    private final PetMapper petMapper;

    public PetCrudServiceImpl(PetRepository petRepository, PetMapper petMapper) {
        this.petRepository = petRepository;
        this.petMapper = petMapper;
    }

    @Override
    public PetResponseDTO getPetById(UUID id) {
        Pet pet = petRepository.findById(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new PetNotFoundException(id));
        return petMapper.toResponseDTO(pet);
    }

    @Override
    public Page<PetResponseDTO> searchPets(String name, Species species, Integer age,
                                           String ownerName, UUID startingAfter, Integer limit) {
        int sanitizedLimit = LimitUtils.sanitize(limit);
        List<Pet> pets = petRepository.findAll(name, species, age, ownerName,
                                               startingAfter, sanitizedLimit + 1);
        return pets.stream()
                .map(petMapper::toResponseDTO)
                .collect(new PageCollector<>(sanitizedLimit));
    }

    @Override
    public PetResponseDTO createPet(CreatePetRequestDTO dto) {
        Pet pet = Pet.create(dto.getName(), dto.getSpecies(), dto.getAge(), dto.getOwnerName());
        Pet saved = petRepository.save(pet);
        return petMapper.toResponseDTO(saved);
    }

    @Override
    public PetResponseDTO updatePet(UUID id, UpdatePetRequestDTO dto) {
        Pet pet = petRepository.findById(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new PetNotFoundException(id));
        pet.updateDetails(dto.getName(), dto.getSpecies(), dto.getAge(), dto.getOwnerName(), dto.getVersion());
        Pet saved = petRepository.save(pet);
        return petMapper.toResponseDTO(saved);
    }

    @Override
    public void deletePet(UUID id) {
        petRepository.softDeleteById(id);
    }
}
