package com.petsmanager.web.mapper;

import com.petsmanager.application.dto.PetResponseDTO;
import com.petsmanager.domain.entity.Pet;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * MapStruct mapper for converting between the Pet domain entity and DTOs.
 * The implementation is registered as a Spring component.
 */
@Mapper(componentModel = "spring")
public interface PetMapper {

    PetResponseDTO toResponseDTO(Pet pet);

    List<PetResponseDTO> toResponseDTOList(List<Pet> pets);
}
