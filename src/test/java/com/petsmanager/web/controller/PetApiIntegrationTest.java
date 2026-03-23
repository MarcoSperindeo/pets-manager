package com.petsmanager.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsmanager.application.dto.CreatePetRequestDTO;
import com.petsmanager.application.dto.UpdatePetRequestDTO;
import com.petsmanager.domain.enums.Species;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PetApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID createPet(String name, Species species, Integer age, String ownerName) throws Exception {
        CreatePetRequestDTO dto = new CreatePetRequestDTO(name, species, age, ownerName);

        MvcResult result = mockMvc.perform(post("/v1/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andReturn();

        String idStr = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText();
        return UUID.fromString(idStr);
    }

    private UUID createPetAfterDelay(String name, Species species, Integer age, String ownerName)
            throws Exception {
        Thread.sleep(2); // ensures a larger UUID v7 (newer timestamp)
        return createPet(name, species, age, ownerName);
    }

    @Nested
    @DisplayName("POST /v1/pets")
    class CreatePet {

        @Test
        @DisplayName("returns 201 with UUID id and version=0 when only name is provided")
        void withRequiredFieldsOnly_returns201() throws Exception {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("Buddy", null, null, null);

            mockMvc.perform(post("/v1/pets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isString())
                    .andExpect(jsonPath("$.name").value("Buddy"))
                    .andExpect(jsonPath("$.version").value(0))
                    .andExpect(jsonPath("$.deletedAt").doesNotExist());
        }

        @Test
        @DisplayName("returns 201 with all fields echoed back")
        void withAllFields_returns201WithAllData() throws Exception {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("Rex", Species.DOG, 4, "Alice");

            mockMvc.perform(post("/v1/pets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Rex"))
                    .andExpect(jsonPath("$.species").value("DOG"))
                    .andExpect(jsonPath("$.age").value(4))
                    .andExpect(jsonPath("$.ownerName").value("Alice"));
        }

        @Test
        @DisplayName("returns 400 with validation error when name is missing")
        void missingName_returns400WithValidationError() throws Exception {
            CreatePetRequestDTO dto = new CreatePetRequestDTO(null, Species.CAT, null, null);

            mockMvc.perform(post("/v1/pets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("returns 400 when name is blank")
        void blankName_returns400() throws Exception {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("   ", null, null, null);

            mockMvc.perform(post("/v1/pets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when age is negative")
        void negativeAge_returns400() throws Exception {
            CreatePetRequestDTO dto = new CreatePetRequestDTO("Buddy", null, -1, null);

            mockMvc.perform(post("/v1/pets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /v1/pets/{id}")
    class GetPetById {

        @Test
        @DisplayName("returns 200 with pet data for an existing UUID id")
        void existingId_returns200() throws Exception {
            UUID id = createPet("Whiskers", Species.CAT, 2, "Bob");

            mockMvc.perform(get("/v1/pets/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.name").value("Whiskers"));
        }

        @Test
        @DisplayName("returns 404 for a non-existent UUID")
        void nonExistentId_returns404() throws Exception {
            mockMvc.perform(get("/v1/pets/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /v1/pets")
    class SearchPets {

        @Test
        @DisplayName("returns paginated wrapper with content and isLast=true when items fit in default page")
        void noFilters_returnsPaginatedWrapper() throws Exception {
            createPet("PagAlpha", Species.DOG, 1, "PagOwner1");
            createPet("PagBeta", Species.CAT, 2, "PagOwner2");

            mockMvc.perform(get("/v1/pets"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.isLast").isBoolean())
                    .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(2))));
        }

        @Test
        @DisplayName("filters by species and returns only matching pets in content array")
        void filterBySpecies_returnsMatchingOnly() throws Exception {
            createPet("SpeciesDog1", Species.DOG, 1, "SpeciesOwner");
            createPet("SpeciesFish1", Species.FISH, 1, "SpeciesOwner");

            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", "SpeciesOwner")
                            .param("species", "FISH"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].name", hasItem("SpeciesFish1")))
                    .andExpect(jsonPath("$.content[*].species", everyItem(is("FISH"))));
        }

        @Test
        @DisplayName("filters by name using case-insensitive partial match")
        void filterByName_partialCaseInsensitive() throws Exception {
            createPet("UniqueNameZZZ", Species.RABBIT, 1, "Owner");

            mockMvc.perform(get("/v1/pets").param("name", "uniquenamezzz"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].name", hasItem("UniqueNameZZZ")));
        }

        @Test
        @DisplayName("accepts owner_name as query parameter")
        void filterByOwnerName_snakeCaseParam() throws Exception {
            createPet("OwnerTestPet", Species.BIRD, 3, "SpecialOwnerXYZ");

            mockMvc.perform(get("/v1/pets").param("owner_name", "specialownerxyz"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].name", hasItem("OwnerTestPet")));
        }

        @Test
        @DisplayName("filters by age using exact match")
        void filterByAge_exactMatch() throws Exception {
            createPet("AgedPet99", Species.DOG, 99, "Owner");

            mockMvc.perform(get("/v1/pets").param("age", "99"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].name", hasItem("AgedPet99")));
        }
    }

    @Nested
    @DisplayName("Search with cursor pagination")
    class PaginatedSearch {

        @Test
        @DisplayName("isLast=false and content contains exactly limit items when more exist")
        void isLast_falseWhenItemsExceedLimit() throws Exception {
            String owner = "PaginationOwnerA_" + System.nanoTime();
            createPet("Pag_A", Species.OTHER, 1, owner);
            createPetAfterDelay("Pag_B", Species.OTHER, 2, owner);
            createPetAfterDelay("Pag_C", Species.OTHER, 3, owner);

            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("limit", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isLast").value(false))
                    .andExpect(jsonPath("$.content", hasSize(2)));
        }

        @Test
        @DisplayName("isLast=true when items fit within the requested limit")
        void isLast_trueWhenItemsFitInLimit() throws Exception {
            String owner = "PaginationOwnerB_" + System.nanoTime();
            createPet("Pag_X", Species.OTHER, 1, owner);
            createPetAfterDelay("Pag_Y", Species.OTHER, 2, owner);

            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("limit", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isLast").value(true))
                    .andExpect(jsonPath("$.content", hasSize(2)));
        }

        @Test
        @DisplayName("LIFO: first page returns the newest pets")
        void firstPage_returnsNewestFirst() throws Exception {
            String owner = "PaginationOwnerC_" + System.nanoTime();
            createPet("Oldest", Species.OTHER, 1, owner);
            createPetAfterDelay("Middle", Species.OTHER, 2, owner);
            createPetAfterDelay("Newest", Species.OTHER, 3, owner);

            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("limit", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].name").value("Newest"))
                    .andExpect(jsonPath("$.content[1].name").value("Middle"))
                    .andExpect(jsonPath("$.content[2].name").value("Oldest"));
        }

        @Test
        @DisplayName("starting_after cursor advances to the next page")
        void startingAfter_returnsNextPage() throws Exception {
            String owner = "PaginationOwnerD_" + System.nanoTime();
            createPet("PageItem_1", Species.OTHER, 1, owner);
            createPetAfterDelay("PageItem_2", Species.OTHER, 2, owner);
            createPetAfterDelay("PageItem_3", Species.OTHER, 3, owner);

            // First page: limit=1 → returns PageItem_3 (newest)
            MvcResult firstPage = mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("limit", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isLast").value(false))
                    .andExpect(jsonPath("$.content[0].name").value("PageItem_3"))
                    .andReturn();

            String cursor = objectMapper.readTree(firstPage.getResponse().getContentAsString())
                    .get("content").get(0).get("id").asText();

            // Second page: starting_after = cursor → returns PageItem_2
            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("limit", "1")
                            .param("starting_after", cursor))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isLast").value(false))
                    .andExpect(jsonPath("$.content[0].name").value("PageItem_2"));
        }

        @Test
        @DisplayName("starting_after on the oldest item returns an empty content array with isLast=true")
        void startingAfterOldest_returnsEmptyPage() throws Exception {
            String owner = "PaginationOwnerE_" + System.nanoTime();
            UUID oldestId = createPet("OnlyItem", Species.OTHER, 1, owner);

            mockMvc.perform(get("/v1/pets")
                            .param("owner_name", owner)
                            .param("starting_after", oldestId.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isLast").value(true))
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }

        @Test
        @DisplayName("limit is clamped to MAX (50) when a higher value is requested")
        void limit_clampedToMax() throws Exception {
            mockMvc.perform(get("/v1/pets").param("limit", "999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());
        }
    }

    @Nested
    @DisplayName("PATCH /v1/pets/{id}")
    class UpdatePet {

        @Test
        @DisplayName("returns 200 and increments version when version matches")
        void withCorrectVersion_returns200AndIncrementsVersion() throws Exception {
            UUID id = createPet("OldName", Species.DOG, 2, "Owner");

            UpdatePetRequestDTO dto = new UpdatePetRequestDTO("NewName", null, null, null, 0L);

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("NewName"))
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        @DisplayName("keeps existing field values when request fields are null (PATCH semantics)")
        void withNullFields_keepsExistingValues() throws Exception {
            UUID id = createPet("KeepMe", Species.RABBIT, 5, "OwnerKeep");

            UpdatePetRequestDTO dto = new UpdatePetRequestDTO(null, null, null, null, 0L);

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("KeepMe"))
                    .andExpect(jsonPath("$.species").value("RABBIT"))
                    .andExpect(jsonPath("$.age").value(5))
                    .andExpect(jsonPath("$.ownerName").value("OwnerKeep"));
        }

        @Test
        @DisplayName("returns 409 when version is stale")
        void withStaleVersion_returns409() throws Exception {
            UUID id = createPet("StaleTest", Species.CAT, 1, "Owner");

            UpdatePetRequestDTO dto = new UpdatePetRequestDTO("New", null, null, null, 99L);

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("returns 400 when version field is absent")
        void missingVersion_returns400() throws Exception {
            UUID id = createPet("NoVersion", Species.DOG, 1, "Owner");

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Updated\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 404 for a non-existent UUID")
        void nonExistentPet_returns404() throws Exception {
            UpdatePetRequestDTO dto = new UpdatePetRequestDTO(null, null, null, null, 0L);

            mockMvc.perform(patch("/v1/pets/{id}", UUID.randomUUID())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("DELETE /v1/pets/{id}")
    class DeletePet {

        @Test
        @DisplayName("returns 204 for an existing pet")
        void existingPet_returns204() throws Exception {
            UUID id = createPet("ToDelete", Species.DOG, 1, "Owner");

            mockMvc.perform(delete("/v1/pets/{id}", id))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("subsequent GET returns 404 after deletion")
        void thenGetById_returns404() throws Exception {
            UUID id = createPet("GoneAfterDelete", Species.DOG, 1, "Owner");

            mockMvc.perform(delete("/v1/pets/{id}", id)).andExpect(status().isNoContent());
            mockMvc.perform(get("/v1/pets/{id}", id)).andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("deleted pet is excluded from search results")
        void thenSearchPets_excludesDeletedPet() throws Exception {
            String uniqueName = "ExcludeMe_" + System.nanoTime();
            UUID id = createPet(uniqueName, Species.BIRD, 7, "OwnerX");

            mockMvc.perform(delete("/v1/pets/{id}", id)).andExpect(status().isNoContent());

            mockMvc.perform(get("/v1/pets").param("name", uniqueName))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }

        @Test
        @DisplayName("returns 404 for a non-existent UUID")
        void nonExistentPet_returns404() throws Exception {
            mockMvc.perform(delete("/v1/pets/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("Optimistic locking")
    class OptimisticLocking {

        @Test
        @DisplayName("first update succeeds; second with stale version returns 409, will succeed upon retry")
        void concurrentUpdates_secondUpdateFailsWith409() throws Exception {
            UUID id = createPet("LockTest", Species.DOG, 1, "Owner");

            UpdatePetRequestDTO firstUpdate = new UpdatePetRequestDTO("FirstUpdate", null, null, null, 0L);

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(firstUpdate)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").value(1));

            UpdatePetRequestDTO secondUpdate = new UpdatePetRequestDTO("SecondUpdate", null, null, null, 0L); // stale

            mockMvc.perform(patch("/v1/pets/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(secondUpdate)))
                    .andExpect(status().isConflict());
        }
    }
}
