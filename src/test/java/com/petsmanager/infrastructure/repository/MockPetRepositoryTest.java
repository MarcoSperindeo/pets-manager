package com.petsmanager.infrastructure.repository;

import com.petsmanager.domain.entity.Pet;
import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.PetNotFoundException;
import com.petsmanager.infrastructure.persistence.mapper.PetPersistenceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MockPetRepositoryTest {

    private MockPetRepository repository;

    @BeforeEach
    void setUp() {
        repository = new MockPetRepository(new PetPersistenceMapper());
    }

    private Pet savedPet(String name, Species species, Integer age, String owner) {
        return repository.save(Pet.create(name, species, age, owner));
    }

    private Pet savedPetAfterDelay(String name, Species species, Integer age, String owner)
            throws InterruptedException {
        Thread.sleep(2); // ensures a different millisecond → larger UUID v7
        return repository.save(Pet.create(name, species, age, owner));
    }

    @Nested
    @DisplayName("save()")
    class Save {

        @Test
        @DisplayName("stores the pet and makes it retrievable by its UUID id")
        void newPet_storesAndCanBeFoundById() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Pet saved = repository.save(pet);

            assertThat(saved.getId()).isNotNull();
            assertThat(repository.findById(saved.getId())).isPresent();
        }

        @Test
        @DisplayName("each pet has a unique UUID assigned at creation time")
        void multiplePets_eachHasUniqueId() {
            Pet saved1 = savedPet("Buddy", Species.DOG, 3, "John");
            Pet saved2 = savedPet("Whiskers", Species.CAT, 2, "Jane");

            assertThat(saved1.getId()).isNotEqualTo(saved2.getId());
        }

        @Test
        @DisplayName("re-saving an updated pet reflects the new state")
        void updatedPet_reflectsNewState() {
            Pet pet = savedPet("Buddy", Species.DOG, 3, "John");
            pet.updateDetails("Max", null, null, null, 0L);
            repository.save(pet);

            Optional<Pet> found = repository.findById(pet.getId());
            assertThat(found).isPresent();
            assertThat(found.get().getName()).isEqualTo("Max");
            assertThat(found.get().getVersion()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("findById()")
    class FindById {

        @Test
        @DisplayName("returns the pet for an existing id")
        void existingId_returnsPet() {
            Pet pet = savedPet("Buddy", Species.DOG, 3, "John");

            Optional<Pet> found = repository.findById(pet.getId());

            assertThat(found).isPresent();
            assertThat(found.get().getName()).isEqualTo("Buddy");
        }

        @Test
        @DisplayName("returns empty for a non-existent id")
        void nonExistentId_returnsEmpty() {
            assertThat(repository.findById(UUID.randomUUID())).isEmpty();
        }

        @Test
        @DisplayName("still returns a soft-deleted pet (caller is responsible for the isDeleted check)")
        void softDeletedPet_stillReturns() {
            Pet pet = savedPet("Buddy", Species.DOG, 3, "John");
            repository.softDeleteById(pet.getId());

            Optional<Pet> found = repository.findById(pet.getId());

            assertThat(found).isPresent();
            assertThat(found.get().isDeleted()).isTrue();
        }
    }

    @Nested
    @DisplayName("findAll()")
    class FindAll {

        @Nested
        @DisplayName("filters")
        class Filters {

            @Test
            @DisplayName("excludes soft-deleted pets when no filters are set")
            void noFilters_excludesDeleted() {
                savedPet("Buddy", Species.DOG, 3, "John");
                savedPet("Whiskers", Species.CAT, 2, "Jane");
                Pet toDelete = savedPet("Floppy", Species.RABBIT, 1, "Bob");
                repository.softDeleteById(toDelete.getId());

                List<Pet> result = repository.findAll(null, null, null, null, null, 100);

                assertThat(result).hasSize(2);
                assertThat(result).extracting(Pet::getName)
                        .containsExactlyInAnyOrder("Buddy", "Whiskers");
            }

            @Test
            @DisplayName("includes pets whose deletedAt is in the future (not yet deleted)")
            void futureDeletedAt_includedInResults() {
                Pet pet = savedPet("Buddy", Species.DOG, 3, "John");
                // schedule deletion 1 hour from now — pet should still appear
                pet.scheduleDeletion(Instant.now().plusSeconds(3600));
                repository.save(pet);

                List<Pet> result = repository.findAll(null, null, null, null, null, 100);

                assertThat(result).extracting(Pet::getName).contains("Buddy");
            }

            @Test
            @DisplayName("excludes pets whose deletedAt is in the past")
            void pastDeletedAt_excludedFromResults() {
                Pet pet = savedPet("Buddy", Species.DOG, 3, "John");
                repository.softDeleteById(pet.getId());

                List<Pet> result = repository.findAll(null, null, null, null, null, 100);

                assertThat(result).extracting(Pet::getName).doesNotContain("Buddy");
            }

            @Test
            @DisplayName("filters by species (exact match)")
            void filterBySpecies_returnsMatchingOnly() {
                savedPet("Buddy", Species.DOG, 3, "John");
                savedPet("Rex", Species.DOG, 4, "Alice");
                savedPet("Whiskers", Species.CAT, 2, "Jane");

                List<Pet> result = repository.findAll(null, Species.DOG, null, null, null, 100);

                assertThat(result).hasSize(2)
                        .extracting(Pet::getSpecies).containsOnly(Species.DOG);
            }

            @Test
            @DisplayName("filters by name (case-insensitive partial match)")
            void filterByName_caseInsensitivePartialMatch() {
                savedPet("Buddy", Species.DOG, 3, "John");
                savedPet("buddy boy", Species.DOG, 1, "Jane");
                savedPet("Rex", Species.DOG, 4, "Alice");

                List<Pet> result = repository.findAll("bUdDy", null, null, null, null, 100);

                assertThat(result).hasSize(2);
            }

            @Test
            @DisplayName("filters by age (exact match)")
            void filterByAge_exactMatch() {
                savedPet("Buddy", Species.DOG, 3, "John");
                savedPet("Rex", Species.DOG, 5, "Alice");

                List<Pet> result = repository.findAll(null, null, 3, null, null, 100);

                assertThat(result).hasSize(1)
                        .first().extracting(Pet::getName).isEqualTo("Buddy");
            }

            @Test
            @DisplayName("filters by ownerName (case-insensitive partial match)")
            void filterByOwnerName_caseInsensitivePartialMatch() {
                savedPet("Buddy", Species.DOG, 3, "John Smith");
                savedPet("Rex", Species.DOG, 5, "Johnny Walker");
                savedPet("Whiskers", Species.CAT, 2, "Jane");

                List<Pet> result = repository.findAll(null, null, null, "john", null, 100);

                assertThat(result).hasSize(2);
            }

            @Test
            @DisplayName("excludes pets with null ownerName when ownerName filter is set")
            void nullOwnerName_notReturnedWhenOwnerNameFilterSet() {
                savedPet("Buddy", Species.DOG, 3, null);
                savedPet("Rex", Species.DOG, 5, "John");

                List<Pet> result = repository.findAll(null, null, null, "john", null, 100);

                assertThat(result).hasSize(1)
                        .first().extracting(Pet::getName).isEqualTo("Rex");
            }

            @Test
            @DisplayName("applies all filters together (AND semantics)")
            void combinedFilters_appliesAll() {
                savedPet("Buddy", Species.DOG, 3, "John");
                savedPet("Max", Species.DOG, 3, "Jane");
                savedPet("Whiskers", Species.CAT, 3, "John");

                List<Pet> result = repository.findAll(null, Species.DOG, 3, "John", null, 100);

                assertThat(result).hasSize(1)
                        .first().extracting(Pet::getName).isEqualTo("Buddy");
            }
        }

        @Nested
        @DisplayName("LIFO ordering")
        class Ordering {

            @Test
            @DisplayName("returns pets newest-first (LIFO) by UUID v7 natural order")
            void returnsNewestFirst() throws InterruptedException {
                Pet first = savedPet("First", Species.DOG, 1, "Owner");
                Pet second = savedPetAfterDelay("Second", Species.DOG, 2, "Owner");
                Pet third = savedPetAfterDelay("Third", Species.DOG, 3, "Owner");

                List<Pet> result = repository.findAll(null, Species.DOG, null, "Owner", null, 100);

                assertThat(result).extracting(Pet::getName)
                        .containsExactly("Third", "Second", "First");
            }
        }

        @Nested
        @DisplayName("cursor pagination")
        class CursorPagination {

            @Test
            @DisplayName("limit caps the number of returned items")
            void limit_capsResults() {
                savedPet("A", Species.FISH, 1, "O");
                savedPet("B", Species.FISH, 2, "O");
                savedPet("C", Species.FISH, 3, "O");

                List<Pet> result = repository.findAll(null, Species.FISH, null, "O", null, 2);

                assertThat(result).hasSize(2);
            }

            @Test
            @DisplayName("startingAfter cursor returns only pets older than the cursor")
            void startingAfter_returnsOlderPets() throws InterruptedException {
                Pet first = savedPet("First", Species.BIRD, 1, "CursorOwner");
                Pet second = savedPetAfterDelay("Second", Species.BIRD, 2, "CursorOwner");
                Pet third = savedPetAfterDelay("Third", Species.BIRD, 3, "CursorOwner");

                // cursor = third (newest) → should return second and first, in LIFO order
                List<Pet> result = repository.findAll(null, Species.BIRD, null, "CursorOwner",
                        third.getId(), 100);

                assertThat(result).extracting(Pet::getName)
                        .containsExactly("Second", "First");
            }

            @Test
            @DisplayName("startingAfter pointing to the oldest item returns an empty list")
            void startingAfterOldest_returnsEmpty() throws InterruptedException {
                Pet first = savedPet("First", Species.RABBIT, 1, "EmptyOwner");
                savedPetAfterDelay("Second", Species.RABBIT, 2, "EmptyOwner");

                List<Pet> result = repository.findAll(null, Species.RABBIT, null, "EmptyOwner",
                        first.getId(), 100);

                assertThat(result).isEmpty();
            }

            @Test
            @DisplayName("null startingAfter returns all matching pets up to the limit")
            void nullCursor_returnsFromBeginning() {
                savedPet("A", Species.OTHER, 1, "PagOwner");
                savedPet("B", Species.OTHER, 2, "PagOwner");
                savedPet("C", Species.OTHER, 3, "PagOwner");

                List<Pet> result = repository.findAll(null, Species.OTHER, null, "PagOwner", null, 100);

                assertThat(result).hasSize(3);
            }
        }
    }

    @Nested
    @DisplayName("softDeleteById()")
    class SoftDeleteById {

        @Test
        @DisplayName("marks the pet as deleted")
        void existingPet_setsDeletedAt() {
            Pet pet = savedPet("Buddy", Species.DOG, 3, "John");

            repository.softDeleteById(pet.getId());

            assertThat(repository.findById(pet.getId()).get().isDeleted()).isTrue();
        }

        @Test
        @DisplayName("throws PetNotFoundException for a non-existent id")
        void nonExistentId_throwsPetNotFoundException() {
            UUID unknown = UUID.randomUUID();
            assertThatThrownBy(() -> repository.softDeleteById(unknown))
                    .isInstanceOf(PetNotFoundException.class)
                    .hasMessageContaining(unknown.toString());
        }
    }
}
