package edu.sst.campusequipmentlending;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampusEquipmentLendingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentItemRepository equipmentItemRepository;

    @Autowired
    private LendingDeskProfileRepository profileRepository;

    @BeforeEach
    void cleanDatabase() {
        equipmentItemRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndCrudFlow() throws Exception {
        String profilePayload = """
                {
                  "name": "Media Lab Lending Desk",
                  "email": "media-desk@example.test",
                  "description": "Camera and audio equipment",
                  "tags": ["media"]
                }
                """;

        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name", is("Media Lab Lending Desk")))
                .andExpect(jsonPath("$.email", is("media-desk@example.test")))
                .andExpect(jsonPath("$.description", is("Camera and audio equipment")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("media")))
                .andReturn();

        long profileId = readId(profileResult);

        String listingPayload = """
                {
                  "name": "Camera CAM-014",
                  "description": "Mirrorless camera kit with battery and bag",
                  "tags": ["camera"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        MvcResult listingResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listingPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name", is("Camera CAM-014")))
                .andExpect(jsonPath("$.description", is("Mirrorless camera kit with battery and bag")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("camera")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)))
                .andReturn();

        long listingId = readId(listingResult);

        // List & retrieve by ID
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Media Lab Lending Desk")));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Camera CAM-014")));

        // Mixed-case tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) profileId)));

        mockMvc.perform(get("/api/listings/search").param("tag", "CaMeRa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) listingId)));

        // Retrieve listing through its owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Camera CAM-014")));

        // No results returns empty array
        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void putReplacesFullStateAndPatchPreservesUnspecifiedFields() throws Exception {
        long profileId = createProfile("Audio Desk", "audio@example.test", "Microphones and recorders", "[\"audio\"]");
        long listingId = createListing("Mic MIC-001", "Shotgun microphone", "[\"microphone\"]", profileId);

        // PUT replaces full editable state on profile
        String putProfilePayload = """
                {
                  "name": "Media & Audio Desk",
                  "email": "media-audio@example.test",
                  "description": "Updated full description",
                  "tags": ["audio", "media"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProfilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.name", is("Media & Audio Desk")))
                .andExpect(jsonPath("$.email", is("media-audio@example.test")))
                .andExpect(jsonPath("$.description", is("Updated full description")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("audio", "media")));

        // PATCH updates only supplied field on profile, preserving others
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"Patched description\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Media & Audio Desk")))
                .andExpect(jsonPath("$.email", is("media-audio@example.test")))
                .andExpect(jsonPath("$.description", is("Patched description")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("audio", "media")));

        // PUT replaces full editable state on listing
        String putListingPayload = """
                {
                  "name": "Mic MIC-001 Pro",
                  "description": "Shotgun microphone with boom pole",
                  "tags": ["microphone", "boom"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putListingPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) listingId)))
                .andExpect(jsonPath("$.name", is("Mic MIC-001 Pro")))
                .andExpect(jsonPath("$.description", is("Shotgun microphone with boom pole")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("microphone", "boom")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)));

        // PATCH updates only supplied field on listing, preserving others
        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Mic MIC-001 Studio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Mic MIC-001 Studio")))
                .andExpect(jsonPath("$.description", is("Shotgun microphone with boom pole")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("microphone", "boom")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)));
    }

    @Test
    void errorCasesReturnExpectedStatusCodes() throws Exception {
        long profileId = createProfile("Robotics Desk", "robotics@example.test", "Kits and sensors", "[\"robotics\"]");

        // 400 Invalid input on create
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"email\": \"not-an-email\", \"description\": \"\", \"tags\": []}"))
                .andExpect(status().isBadRequest());

        // 400 Explicit null in PATCH
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest());

        // 409 Duplicate contact email (case-insensitive)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Desk",
                                  "email": "ROBOTICS@EXAMPLE.TEST",
                                  "description": "Duplicate email check",
                                  "tags": ["robotics"]
                                }
                                """))
                .andExpect(status().isConflict());

        // 404 Missing profile
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        // 404 Missing listing
        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());

        // 404 Unknown owner when creating listing
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Orphan Kit",
                                  "description": "No valid owner",
                                  "tags": ["kit"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // 404 Unknown owner when listing by owner
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());
    }

    private long createProfile(String name, String email, String description, String tagsJson) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "email": "%s",
                  "description": "%s",
                  "tags": %s
                }
                """.formatted(name, email, description, tagsJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    private long createListing(String name, String description, String tagsJson, long ownerId) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(name, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
