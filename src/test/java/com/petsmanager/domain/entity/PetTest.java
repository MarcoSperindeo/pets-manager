package com.petsmanager.domain.entity;

import com.petsmanager.domain.enums.Species;
import com.petsmanager.domain.exception.VersionMismatchException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PetTest {

    @Nested
    @DisplayName("create()")
    class Create {

        @Test
        @DisplayName("assigns a UUID v7 id immediately")
        void assignsUuidIdImmediately() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            assertThat(pet.getId()).isNotNull();
            // UUID v7: version nibble must be 7
            assertThat((pet.getId().getMostSignificantBits() >> 12) & 0xF).isEqualTo(7L);
        }

        @Test
        @DisplayName("sets all fields and initialises defaults")
        void setsRequiredFieldsAndDefaults() {
            Instant before = Instant.now();
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant after = Instant.now();

            assertThat(pet.getName()).isEqualTo("Buddy");
            assertThat(pet.getSpecies()).isEqualTo(Species.DOG);
            assertThat(pet.getAge()).isEqualTo(3);
            assertThat(pet.getOwnerName()).isEqualTo("John");
            assertThat(pet.getVersion()).isEqualTo(0L);
            assertThat(pet.getDeletedAt()).isNull();
            assertThat(pet.getCreatedAt()).isBetween(before, after);
            assertThat(pet.getUpdatedAt()).isEqualTo(pet.getCreatedAt());
        }

        @Test
        @DisplayName("succeeds when optional fields are null")
        void withNullOptionalFields_succeeds() {
            Pet pet = Pet.create("Whiskers", null, null, null);

            assertThat(pet.getSpecies()).isNull();
            assertThat(pet.getAge()).isNull();
            assertThat(pet.getOwnerName()).isNull();
        }

        @Test
        @DisplayName("two pets created in sequence have different UUIDs")
        void twoSequentialPets_haveDifferentIds() {
            Pet pet1 = Pet.create("A", Species.DOG, 1, null);
            Pet pet2 = Pet.create("B", Species.CAT, 2, null);

            assertThat(pet1.getId()).isNotEqualTo(pet2.getId());
        }
    }

    @Nested
    @DisplayName("reconstitute()")
    class Reconstitute {

        @Test
        @DisplayName("restores all fields exactly as provided without generating new UUID or timestamps")
        void restoresAllFieldsExactly() {
            UUID id = UUID.randomUUID();
            Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
            Instant updatedAt = Instant.parse("2024-06-01T00:00:00Z");
            Instant deletedAt = Instant.parse("2024-12-01T00:00:00Z");

            Pet pet = Pet.reconstitute(id, "Buddy", Species.DOG, 3, "John",
                    createdAt, updatedAt, 5L, deletedAt);

            assertThat(pet.getId()).isEqualTo(id);
            assertThat(pet.getName()).isEqualTo("Buddy");
            assertThat(pet.getSpecies()).isEqualTo(Species.DOG);
            assertThat(pet.getAge()).isEqualTo(3);
            assertThat(pet.getOwnerName()).isEqualTo("John");
            assertThat(pet.getCreatedAt()).isEqualTo(createdAt);
            assertThat(pet.getUpdatedAt()).isEqualTo(updatedAt);
            assertThat(pet.getVersion()).isEqualTo(5L);
            assertThat(pet.getDeletedAt()).isEqualTo(deletedAt);
        }

        @Test
        @DisplayName("reconstituted pet with null deletedAt is not considered deleted")
        void withNullDeletedAt_isNotDeleted() {
            Pet pet = Pet.reconstitute(UUID.randomUUID(), "Buddy", Species.DOG, 3, "John",
                    Instant.now(), Instant.now(), 0L, null);

            assertThat(pet.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("reconstituted pet with past deletedAt is considered deleted")
        void withPastDeletedAt_isDeleted() {
            Instant past = Instant.now().minusSeconds(60);
            Pet pet = Pet.reconstitute(UUID.randomUUID(), "Buddy", Species.DOG, 3, "John",
                    Instant.now(), Instant.now(), 0L, past);

            assertThat(pet.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("reconstituted pet with future deletedAt is not yet considered deleted")
        void withFutureDeletedAt_isNotYetDeleted() {
            Instant future = Instant.now().plusSeconds(3600);
            Pet pet = Pet.reconstitute(UUID.randomUUID(), "Buddy", Species.DOG, 3, "John",
                    Instant.now(), Instant.now(), 0L, future);

            assertThat(pet.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("uses the provided id instead of generating a new UUID")
        void usesProvidedId_notGenerated() {
            UUID specificId = UUID.fromString("018e4a2b-1234-7abc-8def-000000000001");
            Pet pet = Pet.reconstitute(specificId, "Rex", Species.CAT, 1, null,
                    Instant.now(), Instant.now(), 0L, null);

            assertThat(pet.getId()).isEqualTo(specificId);
        }
    }

    @Nested
    @DisplayName("softDelete()")
    class SoftDelete {

        @Test
        @DisplayName("isDeleted() returns false before deletion")
        void isDeleted_returnsFalse_whenNotDeleted() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            assertThat(pet.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("sets deletedAt and refreshes updatedAt")
        void setsDeletedAtAndUpdatesUpdatedAt() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant before = Instant.now();
            pet.softDelete();
            Instant after = Instant.now();

            assertThat(pet.isDeleted()).isTrue();
            assertThat(pet.getDeletedAt()).isBetween(before, after);
            assertThat(pet.getUpdatedAt()).isEqualTo(pet.getDeletedAt());
        }
    }

    @Nested
    @DisplayName("scheduleDeletion()")
    class ScheduleDeletion {

        @Test
        @DisplayName("pet is not yet deleted when scheduledAt is in the future")
        void futureScheduledAt_petIsNotYetDeleted() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant future = Instant.now().plusSeconds(3600);

            pet.scheduleDeletion(future);

            assertThat(pet.getDeletedAt()).isEqualTo(future);
            assertThat(pet.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("pet is immediately deleted when scheduledAt is in the past")
        void pastScheduledAt_petIsConsideredDeleted() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant past = Instant.now().minusSeconds(60);

            pet.scheduleDeletion(past);

            assertThat(pet.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("refreshes updatedAt to the scheduling instant")
        void refreshesUpdatedAt() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant before = Instant.now();
            pet.scheduleDeletion(Instant.now().plusSeconds(3600));
            Instant after = Instant.now();

            assertThat(pet.getUpdatedAt()).isBetween(before, after);
        }

        @Test
        @DisplayName("throws IllegalArgumentException when scheduledAt is null")
        void nullScheduledAt_throwsIllegalArgumentException() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            assertThatThrownBy(() -> pet.scheduleDeletion(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("updateDetails()")
    class UpdateDetails {

        @Test
        @DisplayName("updates all fields and increments version when version matches")
        void withCorrectVersion_updatesFieldsAndIncrementsVersion() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");
            Instant before = Instant.now();

            pet.updateDetails("Max", Species.CAT, 5, "Jane", 0L);

            assertThat(pet.getName()).isEqualTo("Max");
            assertThat(pet.getSpecies()).isEqualTo(Species.CAT);
            assertThat(pet.getAge()).isEqualTo(5);
            assertThat(pet.getOwnerName()).isEqualTo("Jane");
            assertThat(pet.getVersion()).isEqualTo(1L);
            assertThat(pet.getUpdatedAt()).isAfterOrEqualTo(before);
        }

        @Test
        @DisplayName("keeps existing values for null fields (PATCH semantics)")
        void withNullFields_keepsExistingValues() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            pet.updateDetails(null, null, null, null, 0L);

            assertThat(pet.getName()).isEqualTo("Buddy");
            assertThat(pet.getSpecies()).isEqualTo(Species.DOG);
            assertThat(pet.getAge()).isEqualTo(3);
            assertThat(pet.getOwnerName()).isEqualTo("John");
            assertThat(pet.getVersion()).isEqualTo(1L);
        }

        @Test
        @DisplayName("throws VersionMismatchException when version does not match")
        void withWrongVersion_throwsVersionMismatchException() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            assertThatThrownBy(() -> pet.updateDetails("Max", null, null, null, 99L))
                    .isInstanceOf(VersionMismatchException.class)
                    .hasMessageContaining("99")
                    .hasMessageContaining("0");
        }

        @Test
        @DisplayName("version increments correctly across consecutive updates")
        void consecutiveUpdates_versionIncrementsCorrectly() {
            Pet pet = Pet.create("Buddy", Species.DOG, 3, "John");

            pet.updateDetails("Max", null, null, null, 0L);
            pet.updateDetails("Rex", null, null, null, 1L);

            assertThat(pet.getVersion()).isEqualTo(2L);
            assertThat(pet.getName()).isEqualTo("Rex");
        }
    }
}
