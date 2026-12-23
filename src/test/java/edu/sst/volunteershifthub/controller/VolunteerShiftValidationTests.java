package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.exception.GlobalExceptionHandler;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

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

class VolunteerShiftValidationTests {

    private MockMvc mockMvc;
    private VolunteerShiftService shiftService;

    @BeforeEach
    void setUp() {

        shiftService = mock(VolunteerShiftService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new VolunteerShiftController(shiftService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String validBody(
            String title,
            String description,
            String tagsJson,
            String ownerIdJson) {

        return """
                {
                    "title": "%s",
                    "description": "%s",
                    "causeTags": %s,
                    "ownerId": %s
                }
                """.formatted(
                        title,
                        description,
                        tagsJson,
                        ownerIdJson);
    }

    private String validBody() {

        return validBody(
                "Riverside cleanup",
                "Saturday at the east entrance",
                "[\"cleanup\"]",
                "1");
    }

    private void expectInvalidCreate(String body)
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/listings"))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(shiftService);
    }

    private void expectInvalidPatch(String body)
            throws Exception {

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        verifyNoInteractions(shiftService);
    }

    // Title boundaries

    @ParameterizedTest
    @ValueSource(ints = {1, 101})
    void shouldRejectInvalidTitleLength(int length)
            throws Exception {

        expectInvalidCreate(validBody(
                "T".repeat(length),
                "Valid meeting details",
                "[]",
                "1"));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 100})
    void shouldAcceptValidTitleLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "T".repeat(length),
                                "Valid meeting details",
                                "[]",
                                "1")))
                .andExpect(status().isCreated());

        verify(shiftService).create(
                any(VolunteerShiftCreateRequest.class));
    }

    // Description boundaries

    @ParameterizedTest
    @ValueSource(ints = {4, 1001})
    void shouldRejectInvalidDescriptionLength(int length)
            throws Exception {

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "D".repeat(length),
                "[]",
                "1"));
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 1000})
    void shouldAcceptValidDescriptionLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Cleanup shift",
                                "D".repeat(length),
                                "[]",
                                "1")))
                .andExpect(status().isCreated());

        verify(shiftService).create(
                any(VolunteerShiftCreateRequest.class));
    }

    // Required fields

    @ParameterizedTest
    @ValueSource(strings = {
            "title", "description", "causeTags", "ownerId"
    })
    void shouldRejectMissingRequiredField(String field)
            throws Exception {

        String body = validBody().replaceAll(
                "(?m)^\\s*\"" + field
                        + "\":.*(?:\\R|$)", "");

        body = body.replaceAll(",\\s*}", "}");

        expectInvalidCreate(body);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "title", "description", "causeTags", "ownerId"
    })
    void shouldRejectNullRequiredField(String field)
            throws Exception {

        String body = validBody().replaceAll(
                "(?m)(\"" + field + "\"\\s*:\\s*)[^\\r\\n,]+",
                "$1null");

        expectInvalidCreate(body);
    }

    // Owner ID validation

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "null"})
    void shouldRejectInvalidOwnerId(String ownerId)
            throws Exception {

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "Valid meeting details",
                "[]",
                ownerId));
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 100L})
    void shouldAcceptPositiveOwnerId(long ownerId)
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Cleanup shift",
                                "Valid meeting details",
                                "[]",
                                Long.toString(ownerId))))
                .andExpect(status().isCreated());

        ArgumentCaptor<VolunteerShiftCreateRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftCreateRequest.class);

        verify(shiftService).create(captor.capture());

        assertEquals(
                Long.valueOf(ownerId),
                captor.getValue().getOwnerId());
    }

    // Strict JSON owner ID types

    @ParameterizedTest
    @ValueSource(strings = {
            "1.5", "\"1\"", "\"abc\"", "true", "[]", "{}"
    })
    void shouldRejectIncorrectOwnerIdJsonType(String ownerId)
            throws Exception {

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "Valid meeting details",
                "[]",
                ownerId));
    }

    // Collection size

    @ParameterizedTest
    @ValueSource(ints = {0, 10})
    void shouldAcceptValidTagCount(int count)
            throws Exception {

        String tags = "[" + String.join(",",
                Collections.nCopies(count, "\"cleanup\"")) + "]";

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Cleanup shift",
                                "Valid meeting details",
                                tags,
                                "1")))
                .andExpect(status().isCreated());

        verify(shiftService).create(
                any(VolunteerShiftCreateRequest.class));
    }

    @Test
    void shouldRejectElevenDuplicateTags()
            throws Exception {

        String tags = "[" + String.join(",",
                Collections.nCopies(11, "\"cleanup\"")) + "]";

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "Valid meeting details",
                tags,
                "1"));
    }

    // Individual tag validation

    @ParameterizedTest
    @ValueSource(strings = {
            "[null]", "[\"\"]", "[\"   \"]"
    })
    void shouldRejectInvalidTagElements(String tags)
            throws Exception {

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "Valid meeting details",
                tags,
                "1"));
    }

    @Test
    void shouldRejectOversizedTag() throws Exception {

        expectInvalidCreate(validBody(
                "Cleanup shift",
                "Valid meeting details",
                "[\"" + "T".repeat(41) + "\"]",
                "1"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 40})
    void shouldAcceptValidTagLength(int length)
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Cleanup shift",
                                "Valid meeting details",
                                "[\"" + "T".repeat(length) + "\"]",
                                "1")))
                .andExpect(status().isCreated());

        verify(shiftService).create(
                any(VolunteerShiftCreateRequest.class));
    }

    // Whitespace normalization

    @Test
    void shouldNormalizeCreateRequestBeforeValidation()
            throws Exception {

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "  Cleanup shift  ",
                                "  Valid meeting details  ",
                                "[\"  cleanup  \"]",
                                "1")))
                .andExpect(status().isCreated());

        ArgumentCaptor<VolunteerShiftCreateRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftCreateRequest.class);

        verify(shiftService).create(captor.capture());

        VolunteerShiftCreateRequest request = captor.getValue();

        assertEquals("Cleanup shift", request.getTitle());
        assertEquals("Valid meeting details",
                request.getDescription());
        assertEquals(List.of("cleanup"), request.getCauseTags());
        assertEquals(1L, request.getOwnerId());
    }

    // PUT validation

    @Test
    void shouldAcceptValidReplaceRequest()
            throws Exception {

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isOk());

        verify(shiftService).replace(
                eq(1L),
                any(VolunteerShiftReplaceRequest.class));
    }

    @Test
    void shouldRejectInvalidReplaceRequest()
            throws Exception {

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "A",
                                "Valid meeting details",
                                "[]",
                                "1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(shiftService);
    }

    @Test
    void shouldRejectIncompleteReplaceRequest()
            throws Exception {

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.5", "\"1\""})
    void shouldRejectIncorrectReplaceOwnerIdType(String ownerId)
            throws Exception {

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(
                                "Cleanup shift",
                                "Valid meeting details",
                                "[]",
                                ownerId)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    // PATCH validation

    @ParameterizedTest
    @ValueSource(strings = {
            "title", "description", "causeTags", "ownerId"
    })
    void shouldRejectExplicitNullPatchField(String field)
            throws Exception {

        expectInvalidPatch("{\"" + field + "\":null}");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"title\":\"A\"}",
            "{\"title\":\"   \"}",
            "{\"description\":\"abc\"}",
            "{\"description\":\"   \"}",
            "{\"causeTags\":[null]}",
            "{\"causeTags\":[\"   \"]}",
            "{\"ownerId\":0}",
            "{\"ownerId\":-1}",
            "{\"ownerId\":1.5}",
            "{\"ownerId\":\"1\"}"
    })
    void shouldRejectInvalidPatchValues(String body)
            throws Exception {

        expectInvalidPatch(body);
    }

    @Test
    void shouldRejectElevenDuplicatePatchTags()
            throws Exception {

        String tags = String.join(",",
                Collections.nCopies(11, "\"cleanup\""));

        expectInvalidPatch("{\"causeTags\":[" + tags + "]}");
    }

    @Test
    void shouldAcceptEmptyPatchObject()
            throws Exception {

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        ArgumentCaptor<VolunteerShiftPatchRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftPatchRequest.class);

        verify(shiftService).patch(eq(1L), captor.capture());

        VolunteerShiftPatchRequest request = captor.getValue();

        assertNull(request.getTitle());
        assertNull(request.getDescription());
        assertNull(request.getCauseTags());
        assertNull(request.getOwnerId());
    }

    @Test
    void shouldPreserveOmittedPatchFields()
            throws Exception {

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  Updated shift  "}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<VolunteerShiftPatchRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftPatchRequest.class);

        verify(shiftService).patch(eq(1L), captor.capture());

        VolunteerShiftPatchRequest request = captor.getValue();

        assertEquals("Updated shift", request.getTitle());
        assertNull(request.getDescription());
        assertNull(request.getCauseTags());
        assertNull(request.getOwnerId());
    }

    @Test
    void shouldAcceptEmptyPatchTags()
            throws Exception {

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"causeTags\":[]}"))
                .andExpect(status().isOk());

        ArgumentCaptor<VolunteerShiftPatchRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftPatchRequest.class);

        verify(shiftService).patch(eq(1L), captor.capture());

        assertNotNull(captor.getValue().getCauseTags());
        assertTrue(captor.getValue().getCauseTags().isEmpty());
    }

    @Test
    void shouldAcceptPositivePatchOwnerId()
            throws Exception {

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\":2}"))
                .andExpect(status().isOk());

        ArgumentCaptor<VolunteerShiftPatchRequest> captor =
                ArgumentCaptor.forClass(
                        VolunteerShiftPatchRequest.class);

        verify(shiftService).patch(eq(1L), captor.capture());

        assertEquals(2L, captor.getValue().getOwnerId());
    }

    // Path variable validation

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidGetId(String id)
            throws Exception {

        mockMvc.perform(get("/api/listings/" + id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(shiftService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidPutId(String id)
            throws Exception {

        mockMvc.perform(put("/api/listings/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(shiftService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidPatchId(String id)
            throws Exception {

        mockMvc.perform(patch("/api/listings/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        verifyNoInteractions(shiftService);
    }

    // Owner-specific endpoint

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidOwnerPathId(String ownerId)
            throws Exception {

        mockMvc.perform(
                        get("/api/listings/by-owner/" + ownerId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        verifyNoInteractions(shiftService);
    }

    @Test
    void shouldAcceptPositiveOwnerPathId()
            throws Exception {

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk());

        verify(shiftService).findByOwnerId(1L, 0, 10);
    }

    // Search parameter validation

    @Test
    void shouldRejectMissingSearchTag()
            throws Exception {

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        verifyNoInteractions(shiftService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankSearchTag(String tag)
            throws Exception {

        mockMvc.perform(get("/api/listings/search")
                        .param("tag", tag))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    @Test
    void shouldRejectOversizedSearchTag()
            throws Exception {

        mockMvc.perform(get("/api/listings/search")
                        .param("tag", "T".repeat(41)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 40})
    void shouldNormalizeAndAcceptValidSearchTag(int length)
            throws Exception {

        String tag = "T".repeat(length);

        mockMvc.perform(get("/api/listings/search")
                        .param("tag", "  " + tag + "  "))
                .andExpect(status().isOk());

        verify(shiftService).searchByTag(tag, 0, 10);
    }
}
