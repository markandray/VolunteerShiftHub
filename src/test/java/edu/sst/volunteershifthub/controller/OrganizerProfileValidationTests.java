package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.exception.GlobalExceptionHandler;
import edu.sst.volunteershifthub.service.OrganizerProfileService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrganizerProfileValidationTests {

    private MockMvc mockMvc;
    private OrganizerProfileService organizerService;

    @BeforeEach
    void setUp() {

        organizerService = mock(OrganizerProfileService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new OrganizerProfileController(organizerService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String validBody(
            String name,
            String email,
            String mission,
            String causesJson) {

        return """
                {
                    "organizationName": "%s",
                    "email": "%s",
                    "mission": "%s",
                    "causes": %s
                }
                """.formatted(name, email, mission, causesJson);
    }

    private String validBody() {

        return validBody(
                "Green Earth Foundation",
                "green@example.test",
                "Organizes environmental activities",
                "[\"environment\"]");
    }

    private void expectInvalidCreate(String body) throws Exception {

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(organizerService);
    }

    private void expectInvalidPatch(String body) throws Exception {

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(organizerService);
    }

    // Organization name boundaries

    @ParameterizedTest
    @ValueSource(ints = {1, 101})
    void shouldRejectInvalidOrganizationNameLength(int length)
            throws Exception {

        expectInvalidCreate(validBody(
                "A".repeat(length),
                "green@example.test",
                "Valid mission",
                "[]"));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 100})
    void shouldAcceptValidOrganizationNameLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "A".repeat(length),
                                "green@example.test",
                                "Valid mission",
                                "[]")))
                .andExpect(status().isCreated());

        verify(organizerService).create(
                any(OrganizerProfileCreateRequest.class));
    }

    // Mission boundaries

    @ParameterizedTest
    @ValueSource(ints = {4, 1001})
    void shouldRejectInvalidMissionLength(int length)
            throws Exception {

        expectInvalidCreate(validBody(
                "Green Earth",
                "green@example.test",
                "M".repeat(length),
                "[]"));
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 1000})
    void shouldAcceptValidMissionLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Green Earth",
                                "green@example.test",
                                "M".repeat(length),
                                "[]")))
                .andExpect(status().isCreated());

        verify(organizerService).create(
                any(OrganizerProfileCreateRequest.class));
    }

    // Email validation

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "invalid-email"})
    void shouldRejectInvalidEmail(String email)
            throws Exception {

        expectInvalidCreate(validBody(
                "Green Earth",
                email,
                "Valid mission",
                "[]"));
    }

    @Test
    void shouldRejectOversizedEmail() throws Exception {

        String email = "a".repeat(64) + "@"
                + "b".repeat(63) + "."
                + "c".repeat(63) + "."
                + "d".repeat(63) + ".com";

        expectInvalidCreate(validBody(
                "Green Earth",
                email,
                "Valid mission",
                "[]"));
    }

    // Required fields

    @ParameterizedTest
    @ValueSource(strings = {
            "organizationName", "email", "mission", "causes"
    })
    void shouldRejectMissingRequiredField(String field)
            throws Exception {

        String body = validBody().replaceAll(
                "(?m)^\\s*\"" + field
                        + "\":.*(?:\\R|$)", "");

        body = body.replaceAll(",\\s*}", "}");

        expectInvalidCreate(body);
    }

    // Collection validation

    @Test
    void shouldRejectNullCauses() throws Exception {

        expectInvalidCreate(validBody(
                "Green Earth",
                "green@example.test",
                "Valid mission",
                "null"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 10})
    void shouldAcceptValidCauseCount(int count)
            throws Exception {

        String causes = "[" + String.join(",",
                Collections.nCopies(count, "\"cleanup\"")) + "]";

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Green Earth",
                                "green@example.test",
                                "Valid mission",
                                causes)))
                .andExpect(status().isCreated());

        verify(organizerService).create(
                any(OrganizerProfileCreateRequest.class));
    }

    @Test
    void shouldRejectElevenDuplicateCauses() throws Exception {

        String causes = "[" + String.join(",",
                Collections.nCopies(11, "\"cleanup\"")) + "]";

        expectInvalidCreate(validBody(
                "Green Earth",
                "green@example.test",
                "Valid mission",
                causes));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[null]", "[\"\"]", "[\"   \"]"})
    void shouldRejectInvalidCauseElements(String causes)
            throws Exception {

        expectInvalidCreate(validBody(
                "Green Earth",
                "green@example.test",
                "Valid mission",
                causes));
    }

    @Test
    void shouldRejectCauseLongerThanFortyCharacters()
            throws Exception {

        expectInvalidCreate(validBody(
                "Green Earth",
                "green@example.test",
                "Valid mission",
                "[\"" + "C".repeat(41) + "\"]"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 40})
    void shouldAcceptValidCauseLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Green Earth",
                                "green@example.test",
                                "Valid mission",
                                "[\"" + "C".repeat(length) + "\"]")))
                .andExpect(status().isCreated());

        verify(organizerService).create(
                any(OrganizerProfileCreateRequest.class));
    }

    // Whitespace normalization

    @Test
    void shouldNormalizeCreateRequestBeforeValidation()
            throws Exception {

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "  Green Earth  ",
                                "  green@example.test  ",
                                "  Valid mission  ",
                                "[\"  cleanup  \"]")))
                .andExpect(status().isCreated());

        ArgumentCaptor<OrganizerProfileCreateRequest> captor =
                ArgumentCaptor.forClass(
                        OrganizerProfileCreateRequest.class);

        verify(organizerService).create(captor.capture());

        OrganizerProfileCreateRequest request = captor.getValue();

        assertEquals("Green Earth", request.getOrganizationName());
        assertEquals("green@example.test", request.getEmail());
        assertEquals("Valid mission", request.getMission());
        assertEquals(List.of("cleanup"), request.getCauses());
    }

    // PUT validation

    @Test
    void shouldAcceptValidReplaceRequest() throws Exception {

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isOk());

        verify(organizerService).replace(
                eq(1L),
                any(OrganizerProfileReplaceRequest.class));
    }

    @Test
    void shouldRejectInvalidReplaceRequest() throws Exception {

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "A",
                                "green@example.test",
                                "Valid mission",
                                "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.organizationName").exists());

        verifyNoInteractions(organizerService);
    }

    @Test
    void shouldRejectIncompleteReplaceRequest() throws Exception {

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(organizerService);
    }

    // PATCH explicit null validation

    @ParameterizedTest
    @ValueSource(strings = {
            "organizationName", "email", "mission", "causes"
    })
    void shouldRejectExplicitNullPatchField(String field)
            throws Exception {

        expectInvalidPatch("{\"" + field + "\":null}");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"organizationName\":\"A\"}",
            "{\"organizationName\":\"   \"}",
            "{\"email\":\"invalid-email\"}",
            "{\"email\":\"\"}",
            "{\"mission\":\"abc\"}",
            "{\"causes\":[null]}",
            "{\"causes\":[\"   \"]}"
    })
    void shouldRejectInvalidPatchValues(String body)
            throws Exception {

        expectInvalidPatch(body);
    }

    @Test
    void shouldRejectElevenDuplicatePatchCauses()
            throws Exception {

        String causes = String.join(",",
                Collections.nCopies(11, "\"cleanup\""));

        expectInvalidPatch("{\"causes\":[" + causes + "]}");
    }

    @Test
    void shouldAcceptEmptyPatchObject() throws Exception {

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        ArgumentCaptor<OrganizerProfilePatchRequest> captor =
                ArgumentCaptor.forClass(
                        OrganizerProfilePatchRequest.class);

        verify(organizerService).patch(eq(1L), captor.capture());

        OrganizerProfilePatchRequest request = captor.getValue();

        assertNull(request.getOrganizationName());
        assertNull(request.getEmail());
        assertNull(request.getMission());
        assertNull(request.getCauses());
    }

    @Test
    void shouldPreserveOmittedPatchFields() throws Exception {

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mission":"  Updated mission  "}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<OrganizerProfilePatchRequest> captor =
                ArgumentCaptor.forClass(
                        OrganizerProfilePatchRequest.class);

        verify(organizerService).patch(eq(1L), captor.capture());

        OrganizerProfilePatchRequest request = captor.getValue();

        assertEquals("Updated mission", request.getMission());
        assertNull(request.getOrganizationName());
        assertNull(request.getEmail());
        assertNull(request.getCauses());
    }

    @Test
    void shouldAcceptEmptyPatchCauses() throws Exception {

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"causes\":[]}"))
                .andExpect(status().isOk());

        ArgumentCaptor<OrganizerProfilePatchRequest> captor =
                ArgumentCaptor.forClass(
                        OrganizerProfilePatchRequest.class);

        verify(organizerService).patch(eq(1L), captor.capture());

        assertNotNull(captor.getValue().getCauses());
        assertTrue(captor.getValue().getCauses().isEmpty());
    }

    // Path variable validation

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidGetId(String id) throws Exception {

        mockMvc.perform(get("/api/profiles/" + id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(organizerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidPutId(String id) throws Exception {

        mockMvc.perform(put("/api/profiles/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(organizerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidPatchId(String id) throws Exception {

        mockMvc.perform(patch("/api/profiles/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(organizerService);
    }

    // Search parameter validation

    @Test
    void shouldRejectMissingSearchTag() throws Exception {

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        verifyNoInteractions(organizerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankSearchTag(String tag) throws Exception {

        mockMvc.perform(get("/api/profiles/search")
                        .param("tag", tag))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(organizerService);
    }

    @Test
    void shouldRejectOversizedSearchTag() throws Exception {

        mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "T".repeat(41)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(organizerService);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 40})
    void shouldNormalizeAndAcceptValidSearchTag(int length)
            throws Exception {

        String tag = "T".repeat(length);

        mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "  " + tag + "  "))
                .andExpect(status().isOk());

        verify(organizerService).searchByTag(tag, 0, 10);
    }
}
