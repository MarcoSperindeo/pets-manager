package com.petsmanager.application.service;

import com.petsmanager.application.dto.CreatePetRequestDTO;
import com.petsmanager.application.dto.PetResponseDTO;
import com.petsmanager.application.dto.UpdatePetRequestDTO;
import com.petsmanager.application.pagination.Page;
import com.petsmanager.application.service.impl.PetCrudServiceImpl;
import com.petsmanager.application.utils.LimitUtils;
import com.petsmanager.domain.entity.Pet;
import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.PetNotFoundException;
import com.petsmanager.domain.exception.VersionMismatchException;
import com.petsmanager.domain.repository.PetRepository;
import com.petsmanager.web.mapper.PetMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PetCrudServiceImplTest {

    @Mock
    private PetRepository petRepository;

    @Mock
    private PetMapper petMapper;

    @InjectMocks
    private PetCrudServiceImpl service;

    private Pet samplePet;
    private PetResponseDTO sampleResponse;

    @BeforeEach
    void setUp() {
        // UUID v7 is assigned at creation time — no setId needed
        samplePet = Pet.create("Buddy", Species.DOG, 3, "John");

        sampleResponse = PetResponseDTO.builder()
                .id(samplePet.getId())
                .name("Buddy")
                .species(Species.DOG)
                .age(3)
                .ownerName("John")
                .version(0L)
                .build();
    }

    @Nested
    @DisplayName("getPetById()")
    class GetPetById {

        @Test
        @DisplayName("returns DTO for an existing active pet")
        void existingActivePet_returnsDTO() {
            when(petRepository.findById(samplePet.getId())).thenReturn(Optional.of(samplePet));
            when(petMapper.toResponseDTO(samplePet)).thenReturn(sampleResponse);

            PetResponseDTO result = service.getPetById(samplePet.getId());

            assertThat(result).isEqualTo(sampleResponse);
            verify(petRepository).findById(samplePet.getId());
        }

        @Test
        @DisplayName("throws PetNotFoundException for a non-existent id")
        void nonExistentId_throwsPetNotFoundException() {
            UUID unknown = UUID.randomUUID();
            when(petRepository.findById(unknown)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getPetById(unknown))
                    .isInstanceOf(PetNotFoundException.class)
                    .hasMessageContaining(unknown.toString());
        }

        @Test
        @DisplayName("throws PetNotFoundException for a soft-deleted pet")
        void softDeletedPet_throwsPetNotFoundException() {
            samplePet.softDelete();
            when(petRepository.findById(samplePet.getId())).thenReturn(Optional.of(samplePet));

            assertThatThrownBy(() -> service.getPetById(samplePet.getId()))
                    .isInstanceOf(PetNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("searchPets()")
    class SearchPets {

        @Test
        @DisplayName("delegates to repository with sanitized limit+1 and maps result to PaginatedList")
        void delegatesToRepositoryAndReturnsPaginatedList() {
            int sanitized = LimitUtils.DEFAULT; // null limit → 20
            List<Pet> pets = List.of(samplePet);
            when(petRepository.findAll("Buddy", Species.DOG, 3, "John", null, sanitized + 1))
                    .thenReturn(pets);
            when(petMapper.toResponseDTO(samplePet)).thenReturn(sampleResponse);

            Page<PetResponseDTO> result =
                    service.searchPets("Buddy", Species.DOG, 3, "John", null, null);

            assertThat(result.getContent()).containsExactly(sampleResponse);
            assertThat(result.getIsLast()).isTrue();
        }

        @Test
        @DisplayName("hasMore is true when repository returns limit+1 items")
        void hasMore_trueWhenRepoReturnsExtraItem() {
            int sanitized = LimitUtils.DEFAULT;
            // Repository returns limit+1 items (the "probe" item)
            List<Pet> pets = java.util.Collections.nCopies(sanitized + 1, samplePet);
            when(petRepository.findAll(null, null, null, null, null, sanitized + 1))
                    .thenReturn(pets);
            when(petMapper.toResponseDTO(any(Pet.class))).thenReturn(sampleResponse);

            Page<PetResponseDTO> result =
                    service.searchPets(null, null, null, null, null, null);

            assertThat(result.getIsLast()).isFalse();
            assertThat(result.getContent()).hasSize(sanitized); // probe item stripped
        }

        @Test
        @DisplayName("passes null filters and cursor through to the repository")
        void noFilters_passesNullsToRepository() {
            int sanitized = LimitUtils.DEFAULT;
            when(petRepository.findAll(null, null, null, null, null, sanitized + 1))
                    .thenReturn(List.of(samplePet));
            when(petMapper.toResponseDTO(any())).thenReturn(sampleResponse);

            Page<PetResponseDTO> result =
                    service.searchPets(null, null, null, null, null, null);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getIsLast()).isTrue();
        }

        @Test
        @DisplayName("sanitizes limit: clamps to MAX when above 50")
        void limit_clampedToMax() {
            UUID cursor = UUID.randomUUID();
            when(petRepository.findAll(null, null, null, null, cursor, LimitUtils.MAX + 1))
                    .thenReturn(List.of());

            service.searchPets(null, null, null, null, cursor, 999);

            verify(petRepository).findAll(null, null, null, null, cursor, LimitUtils.MAX + 1);
        }

        @Test
        @DisplayName("sanitizes limit: clamps to MIN when below 1")
        void limit_clampedToMin() {
            when(petRepository.findAll(null, null, null, null, null, LimitUtils.MIN + 1))
                    .thenReturn(List.of());

            service.searchPets(null, null, null, null, null, 0);

            verify(petRepository).findAll(null, null, null, null, null, LimitUtils.MIN + 1);
        }
    }

    @Nested
    @DisplayName("createPet()")
    class CreatePet {

        @Test
        @DisplayName("saves a new pet and returns its DTO")
        void validDTO_savesAndReturnsDTO() {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("Buddy", Species.DOG, 3, "John");

            when(petRepository.save(any(Pet.class))).thenAnswer(inv -> inv.getArgument(0));
            when(petMapper.toResponseDTO(any(Pet.class))).thenReturn(sampleResponse);

            PetResponseDTO result = service.createPet(dto);

            assertThat(result).isEqualTo(sampleResponse);
            ArgumentCaptor<Pet> captor = ArgumentCaptor.forClass(Pet.class);
            verify(petRepository).save(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("Buddy");
            assertThat(captor.getValue().getVersion()).isEqualTo(0L);
            assertThat(captor.getValue().getId()).isNotNull(); // UUID v7 pre-assigned
        }

        @Test
        @DisplayName("preserves null optional fields when only name is provided")
        void onlyNameRequired_nullOptionalFieldsArePreserved() {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("Ghost", null, null, null);

            when(petRepository.save(any(Pet.class))).thenAnswer(inv -> inv.getArgument(0));
            when(petMapper.toResponseDTO(any(Pet.class))).thenReturn(PetResponseDTO.builder().build());

            service.createPet(dto);

            ArgumentCaptor<Pet> captor = ArgumentCaptor.forClass(Pet.class);
            verify(petRepository).save(captor.capture());
            assertThat(captor.getValue().getSpecies()).isNull();
            assertThat(captor.getValue().getAge()).isNull();
            assertThat(captor.getValue().getOwnerName()).isNull();
        }
    }

    @Nested
    @DisplayName("updatePet()")
    class UpdatePet {

        @Test
        @DisplayName("updates fields and returns DTO when version matches")
        void validVersionAndFields_updatesAndReturnsDTO() {
            UpdatePetRequestDTO dto = new UpdatePetRequestDTO("Max", null, null, null, 0L);

            when(petRepository.findById(samplePet.getId())).thenReturn(Optional.of(samplePet));
            when(petRepository.save(samplePet)).thenReturn(samplePet);
            when(petMapper.toResponseDTO(samplePet)).thenReturn(sampleResponse);

            PetResponseDTO result = service.updatePet(samplePet.getId(), dto);

            assertThat(result).isEqualTo(sampleResponse);
            assertThat(samplePet.getName()).isEqualTo("Max");
            assertThat(samplePet.getVersion()).isEqualTo(1L);
        }

        @Test
        @DisplayName("throws VersionMismatchException when version is stale")
        void staleVersion_throwsVersionMismatchException() {
            UpdatePetRequestDTO dto = new UpdatePetRequestDTO("Max", null, null, null, 99L);

            when(petRepository.findById(samplePet.getId())).thenReturn(Optional.of(samplePet));

            assertThatThrownBy(() -> service.updatePet(samplePet.getId(), dto))
                    .isInstanceOf(VersionMismatchException.class);
        }

        @Test
        @DisplayName("throws PetNotFoundException for a non-existent id")
        void nonExistentPet_throwsPetNotFoundException() {
            UUID unknown = UUID.randomUUID();
            UpdatePetRequestDTO dto = new UpdatePetRequestDTO(null, null, null, null, 0L);
            when(petRepository.findById(unknown)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updatePet(unknown, dto))
                    .isInstanceOf(PetNotFoundException.class);
        }

        @Test
        @DisplayName("throws PetNotFoundException for a soft-deleted pet")
        void softDeletedPet_throwsPetNotFoundException() {
            samplePet.softDelete();
            UpdatePetRequestDTO dto = new UpdatePetRequestDTO(null, null, null, null, 0L);
            when(petRepository.findById(samplePet.getId())).thenReturn(Optional.of(samplePet));

            assertThatThrownBy(() -> service.updatePet(samplePet.getId(), dto))
                    .isInstanceOf(PetNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("deletePet()")
    class DeletePet {

        @Test
        @DisplayName("delegates soft-delete to the repository")
        void existingPet_delegatesToRepository() {
            doNothing().when(petRepository).softDeleteById(samplePet.getId());

            service.deletePet(samplePet.getId());

            verify(petRepository).softDeleteById(samplePet.getId());
        }

        @Test
        @DisplayName("propagates PetNotFoundException from the repository")
        void nonExistentPet_propagatesException() {
            UUID unknown = UUID.randomUUID();
            doThrow(new PetNotFoundException(unknown)).when(petRepository).softDeleteById(unknown);

            assertThatThrownBy(() -> service.deletePet(unknown))
                    .isInstanceOf(PetNotFoundException.class);
        }
    }
}
