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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
    void sampleWalkthroughAndPaginatedRoutes() throws Exception {
        long profile1 = createProfile("Media Lab Lending Desk", "media-desk@example.test", "Camera and audio equipment", "[\"media\"]");
        long profile2 = createProfile("Audio Lab Lending Desk", "audio-desk@example.test", "Microphones and studio gear", "[\"media\", \"audio\"]");
        long profile3 = createProfile("Robotics Lending Desk", "robotics-desk@example.test", "Sensors and robotics kits", "[\"robotics\"]");

        long listing1 = createListing("Camera CAM-014", "Mirrorless camera kit with battery and bag", "[\"camera\"]", profile1);
        long listing2 = createListing("Camera CAM-015", "Cinema camera kit with tripod and lens", "[\"camera\", \"video\"]", profile1);
        long listing3 = createListing("Mic MIC-002", "Shotgun microphone with windshield", "[\"audio\"]", profile2);

        // 1. GET /api/profiles paginated (page 0, size 2)
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id", is((int) profile1)))
                .andExpect(jsonPath("$.content[1].id", is((int) profile2)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)));

        // Out-of-range page returns empty content with accurate totals
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(5)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // 2. GET /api/profiles/search paginated
        mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) profile1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)));

        // 3. GET /api/listings paginated
        mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) listing3)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // 4. GET /api/listings/search paginated (tag=camera)
        mockMvc.perform(get("/api/listings/search").param("tag", "camera").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id", is((int) listing1)))
                .andExpect(jsonPath("$.content[1].id", is((int) listing2)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        // 5. GET /api/listings/by-owner/{ownerId} paginated
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profile1).param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) listing1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        // No matches: totalPages=0, first=true, last=true
        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profile3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void putAndPatchRulesIncludingEmptyNoOpAndClearingTags() throws Exception {
        long profileId = createProfile("Audio Desk", "audio@example.test", "Microphones and recorders", "[\"audio\"]");
        long listingId = createListing("Mic MIC-001", "Shotgun microphone", "[\"microphone\"]", profileId);

        // Empty PATCH body {} is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Audio Desk")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("audio")));

        // PATCH with [] clears tags
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Audio Desk")))
                .andExpect(jsonPath("$.tags", hasSize(0)));

        // PUT replaces full editable state
        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mic MIC-001 Pro",
                                  "description": "Shotgun microphone with boom pole",
                                  "tags": ["microphone", "boom"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Mic MIC-001 Pro")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("microphone", "boom")));

        // PATCH updates only supplied field
        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Mic MIC-001 Studio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Mic MIC-001 Studio")))
                .andExpect(jsonPath("$.description", is("Shotgun microphone with boom pole")));
    }

    @Test
    void validationErrorsAndErrorResponseStructure() throws Exception {
        long profileId = createProfile("Robotics Desk", "robotics@example.test", "Kits and sensors", "[\"robotics\"]");

        // Invalid POST: trimmed name too short (" a "), invalid email, short description
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \" a \", \"email\": \"bad\", \"description\": \"1234\", \"tags\": [\" \"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.description").exists());

        // Invalid PUT: non-positive ownerId
        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Valid Name\", \"description\": \"Valid description\", \"tags\": [], \"ownerId\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.ownerId").exists());

        // Invalid PATCH: explicit null for required field
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.path", is("/api/profiles/" + profileId)))
                .andExpect(jsonPath("$.errors").isMap());

        // Invalid ID (0 or negative)
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.id").exists());

        // Invalid paging (page=-1, size=101)
        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        // Missing required tag parameter
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.tag").exists());

        // Malformed JSON
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        // Wrong parameter type
        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.id").exists());

        // Duplicate email (409)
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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Missing resources (404)
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        // Framework HTTP errors preserved (405, 415)
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status", is(405)));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status", is(415)));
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
