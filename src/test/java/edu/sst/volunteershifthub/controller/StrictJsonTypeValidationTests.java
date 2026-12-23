package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.exception.GlobalExceptionHandler;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.stream.Stream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StrictJsonTypeValidationTests {

    private MockMvc mockMvc;

    private OrganizerProfileService organizerService;
    private VolunteerShiftService shiftService;

    @BeforeEach
    void setUp() {

        organizerService = mock(OrganizerProfileService.class);
        shiftService = mock(VolunteerShiftService.class);

        mockMvc = MockMvcBuilders.standaloneSetup(
                new OrganizerProfileController(organizerService),
                new VolunteerShiftController(shiftService)
        )
        .setControllerAdvice(new GlobalExceptionHandler())
        .build();
    }

    private static String organizerBody(
            String field,
            String value) {

        return """
                {
                  "organizationName": %s,
                  "email": %s,
                  "mission": %s,
                  "causes": %s
                }
                """.formatted(
                field.equals("organizationName")
                        ? value : "\"Community Group\"",
                field.equals("email")
                        ? value : "\"group@example.test\"",
                field.equals("mission")
                        ? value : "\"Organizes community activities\"",
                field.equals("causes")
                        ? value : "[\"environment\"]"
        );
    }

    private static String shiftBody(
            String field,
            String value) {

        return """
                {
                  "title": %s,
                  "description": %s,
                  "causeTags": %s,
                  "ownerId": 1
                }
                """.formatted(
                field.equals("title")
                        ? value : "\"Community Cleanup\"",
                field.equals("description")
                        ? value : "\"Meet at the community center\"",
                field.equals("causeTags")
                        ? value : "[\"environment\"]"
        );
    }

    static Stream<String> invalidOrganizerBodies() {

        return Stream.of(
                organizerBody("organizationName", "12345"),
                organizerBody("organizationName", "true"),
                organizerBody("mission", "123456"),
                organizerBody("mission", "false"),
                organizerBody("causes", "[123]"),
                organizerBody("causes", "[true]"),
                organizerBody("causes", "\"environment\""),
                organizerBody("causes", "{}")
        );
    }

    static Stream<String> invalidShiftBodies() {

        return Stream.of(
                shiftBody("title", "12345"),
                shiftBody("title", "true"),
                shiftBody("description", "123456"),
                shiftBody("description", "false"),
                shiftBody("causeTags", "[123]"),
                shiftBody("causeTags", "[true]"),
                shiftBody("causeTags", "\"environment\""),
                shiftBody("causeTags", "{}")
        );
    }

    private void assertRejected(
            MockHttpServletRequestBuilder request,
            String body) throws Exception {

        mockMvc.perform(
                request.contentType(MediaType.APPLICATION_JSON)
                       .content(body)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(
                organizerService,
                shiftService
        );
    }

    @ParameterizedTest
    @MethodSource("invalidOrganizerBodies")
    void shouldRejectIncorrectOrganizerCreateTypes(
            String body) throws Exception {

        assertRejected(post("/api/profiles"), body);
    }

    @ParameterizedTest
    @MethodSource("invalidOrganizerBodies")
    void shouldRejectIncorrectOrganizerReplaceTypes(
            String body) throws Exception {

        assertRejected(put("/api/profiles/1"), body);
    }

    @ParameterizedTest
    @MethodSource("invalidOrganizerBodies")
    void shouldRejectIncorrectOrganizerPatchTypes(
            String body) throws Exception {

        assertRejected(patch("/api/profiles/1"), body);
    }

    @ParameterizedTest
    @MethodSource("invalidShiftBodies")
    void shouldRejectIncorrectShiftCreateTypes(
            String body) throws Exception {

        assertRejected(post("/api/listings"), body);
    }

    @ParameterizedTest
    @MethodSource("invalidShiftBodies")
    void shouldRejectIncorrectShiftReplaceTypes(
            String body) throws Exception {

        assertRejected(put("/api/listings/1"), body);
    }

    @ParameterizedTest
    @MethodSource("invalidShiftBodies")
    void shouldRejectIncorrectShiftPatchTypes(
            String body) throws Exception {

        assertRejected(patch("/api/listings/1"), body);
    }
}
