package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;

import edu.sst.volunteershifthub.exception.GlobalExceptionHandler;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;

import edu.sst.volunteershifthub.service.OrganizerProfileService;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ControllerPaginationTests {

    private MockMvc mockMvc;

    private OrganizerProfileService organizerService;

    private VolunteerShiftService shiftService;

    private static final Long OWNER_ID = 1L;

    private static final String TAG = "environment";

    private static final String PROFILES = "/api/profiles";

    private static final String PROFILE_SEARCH =
            "/api/profiles/search";

    private static final String LISTINGS = "/api/listings";

    private static final String LISTING_SEARCH =
            "/api/listings/search";

    private static final String BY_OWNER =
            "/api/listings/by-owner/1";

    @BeforeEach
    void setUp() {

        organizerService = mock(OrganizerProfileService.class);

        shiftService = mock(VolunteerShiftService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new OrganizerProfileController(
                                organizerService
                        ),
                        new VolunteerShiftController(
                                shiftService
                        )
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();
    }

    // ==========================================
    // Test data and endpoint helpers
    // ==========================================

    private static Stream<String> endpoints() {

        return Stream.of(
                PROFILES,
                PROFILE_SEARCH,
                LISTINGS,
                LISTING_SEARCH,
                BY_OWNER
        );
    }

    private static Stream<String> searchEndpoints() {

        return Stream.of(
                PROFILE_SEARCH,
                LISTING_SEARCH
        );
    }

    private boolean isOrganizerEndpoint(String endpoint) {

        return endpoint.startsWith(PROFILES);
    }

    private MockHttpServletRequestBuilder request(
            String endpoint) {

        var builder = get(endpoint);

        if (endpoint.endsWith("/search")) {

            builder.param("tag", "  " + TAG + "  ");
        }

        return builder;
    }

    private OrganizerProfileResponse organizerResponse() {

        return new OrganizerProfileResponse(
                1L,
                "Environment Collective",
                "environment@example.test",
                "Organizes community cleanup activities",
                Set.of("environment")
        );
    }

    private VolunteerShiftResponse shiftResponse() {

        return new VolunteerShiftResponse(
                1L,
                "Riverside Cleanup",
                "Saturday at the community center",
                Set.of("environment"),
                OWNER_ID
        );
    }

    private void stubPage(
            String endpoint,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            boolean emptyContent) {

        if (isOrganizerEndpoint(endpoint)) {

            List<OrganizerProfileResponse> content =
                    emptyContent
                            ? List.of()
                            : List.of(organizerResponse());

            var response = new OrganizerProfilePageResponse(
                    content,
                    page,
                    size,
                    totalElements,
                    totalPages,
                    first,
                    last
            );

            switch (endpoint) {

                case PROFILES ->
                        when(organizerService.findAll(
                                page, size
                        )).thenReturn(response);

                case PROFILE_SEARCH ->
                        when(organizerService.searchByTag(
                                TAG, page, size
                        )).thenReturn(response);

                default -> throw new IllegalArgumentException(
                        "Unknown organizer endpoint"
                );
            }

        } else {

            List<VolunteerShiftResponse> content =
                    emptyContent
                            ? List.of()
                            : List.of(shiftResponse());

            var response = new VolunteerShiftPageResponse(
                    content,
                    page,
                    size,
                    totalElements,
                    totalPages,
                    first,
                    last
            );

            switch (endpoint) {

                case LISTINGS ->
                        when(shiftService.findAll(
                                page, size
                        )).thenReturn(response);

                case LISTING_SEARCH ->
                        when(shiftService.searchByTag(
                                TAG, page, size
                        )).thenReturn(response);

                case BY_OWNER ->
                        when(shiftService.findByOwnerId(
                                OWNER_ID, page, size
                        )).thenReturn(response);

                default -> throw new IllegalArgumentException(
                        "Unknown volunteer shift endpoint"
                );
            }
        }
    }

    private void verifyServiceCall(
            String endpoint,
            int page,
            int size) {

        switch (endpoint) {

            case PROFILES ->
                    verify(organizerService).findAll(
                            page, size
                    );

            case PROFILE_SEARCH ->
                    verify(organizerService).searchByTag(
                            TAG, page, size
                    );

            case LISTINGS ->
                    verify(shiftService).findAll(
                            page, size
                    );

            case LISTING_SEARCH ->
                    verify(shiftService).searchByTag(
                            TAG, page, size
                    );

            case BY_OWNER ->
                    verify(shiftService).findByOwnerId(
                            OWNER_ID, page, size
                    );

            default -> throw new IllegalArgumentException(
                    "Unknown endpoint"
            );
        }

        verifyNoMoreInteractions(
                organizerService,
                shiftService
        );
    }

    // ==========================================
    // Response assertion helpers
    // ==========================================

    private void assertPage(
            ResultActions result,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            int contentSize) throws Exception {

        result
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()")
                        .value(contentSize))
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.totalElements")
                        .value(totalElements))
                .andExpect(jsonPath("$.totalPages")
                        .value(totalPages))
                .andExpect(jsonPath("$.first").value(first))
                .andExpect(jsonPath("$.last").value(last));
    }

    private void assertContent(
            String endpoint,
            ResultActions result) throws Exception {

        result
                .andExpect(jsonPath("$.content[0].id")
                        .value(1))
                .andExpect(jsonPath("$.content[0].length()")
                        .value(5));

        if (isOrganizerEndpoint(endpoint)) {

            result
                    .andExpect(jsonPath(
                            "$.content[0].organizationName"
                    ).value("Environment Collective"))
                    .andExpect(jsonPath(
                            "$.content[0].email"
                    ).value("environment@example.test"))
                    .andExpect(jsonPath(
                            "$.content[0].mission"
                    ).value(
                            "Organizes community cleanup activities"
                    ))
                    .andExpect(jsonPath(
                            "$.content[0].causes[0]"
                    ).value("environment"));

        } else {

            result
                    .andExpect(jsonPath(
                            "$.content[0].title"
                    ).value("Riverside Cleanup"))
                    .andExpect(jsonPath(
                            "$.content[0].description"
                    ).value(
                            "Saturday at the community center"
                    ))
                    .andExpect(jsonPath(
                            "$.content[0].causeTags[0]"
                    ).value("environment"))
                    .andExpect(jsonPath(
                            "$.content[0].ownerId"
                    ).value(1));
        }
    }

    private void assertBadRequest(
            MockHttpServletRequestBuilder request,
            String endpoint,
            String errorField) throws Exception {

        var result = mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(endpoint))
                .andExpect(jsonPath("$.errors").isMap());

        if (errorField != null) {

            result.andExpect(
                    jsonPath("$.errors." + errorField)
                            .isNotEmpty()
            );
        }

        verifyNoInteractions(
                organizerService,
                shiftService
        );
    }

    // ==========================================
    // Default pagination: 5 executions
    // ==========================================

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldApplyDefaultPagination(String endpoint)
            throws Exception {

        stubPage(
                endpoint,
                0, 10, 1, 1,
                true, true, false
        );

        var result = mockMvc.perform(request(endpoint));

        assertPage(
                result,
                0, 10, 1, 1,
                true, true, 1
        );

        assertContent(endpoint, result);

        verifyServiceCall(endpoint, 0, 10);
    }

    // ==========================================
    // Explicit pagination: 5 executions
    // ==========================================

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldAcceptExplicitPagination(String endpoint)
            throws Exception {

        stubPage(
                endpoint,
                2, 5, 11, 3,
                false, true, false
        );

        var result = mockMvc.perform(
                request(endpoint)
                        .param("page", "2")
                        .param("size", "5")
        );

        assertPage(
                result,
                2, 5, 11, 3,
                false, true, 1
        );

        assertContent(endpoint, result);

        verifyServiceCall(endpoint, 2, 5);
    }

    // ==========================================
    // Valid size boundaries: 10 executions
    // ==========================================

    private static Stream<Arguments> validSizes() {

        return endpoints().flatMap(endpoint ->
                Stream.of(1, 100).map(size ->
                        Arguments.of(endpoint, size)
                )
        );
    }

    @ParameterizedTest
    @MethodSource("validSizes")
    void shouldAcceptValidSizeBoundaries(
            String endpoint,
            int size) throws Exception {

        stubPage(
                endpoint,
                0, size, 1, 1,
                true, true, false
        );

        var result = mockMvc.perform(
                request(endpoint)
                        .param("size", String.valueOf(size))
        );

        assertPage(
                result,
                0, size, 1, 1,
                true, true, 1
        );

        verifyServiceCall(endpoint, 0, size);
    }

    // ==========================================
    // Invalid pagination: 50 executions
    // ==========================================

    private static Stream<Arguments> invalidPagination() {

        return endpoints().flatMap(endpoint ->
                Stream.of(
                        Arguments.of(endpoint, "page", "-1"),
                        Arguments.of(endpoint, "page", "abc"),
                        Arguments.of(endpoint, "page", "1.5"),
                        Arguments.of(endpoint, "page", "true"),
                        Arguments.of(
                                endpoint, "page", "2147483648"
                        ),
                        Arguments.of(endpoint, "size", "-1"),
                        Arguments.of(endpoint, "size", "0"),
                        Arguments.of(endpoint, "size", "101"),
                        Arguments.of(endpoint, "size", "abc"),
                        Arguments.of(endpoint, "size", "2.5")
                )
        );
    }

    @ParameterizedTest
    @MethodSource("invalidPagination")
    void shouldRejectInvalidPagination(
            String endpoint,
            String parameter,
            String value) throws Exception {

        assertBadRequest(
                request(endpoint).param(parameter, value),
                endpoint,
                parameter
        );
    }

    // ==========================================
    // Empty result sets: 5 executions
    // ==========================================

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldSerializeEmptyPages(String endpoint)
            throws Exception {

        stubPage(
                endpoint,
                5, 10, 0, 0,
                true, true, true
        );

        var result = mockMvc.perform(
                request(endpoint).param("page", "5")
        );

        assertPage(
                result,
                5, 10, 0, 0,
                true, true, 0
        );

        verifyServiceCall(endpoint, 5, 10);
    }

    // ==========================================
    // Out-of-range pages: 5 executions
    // ==========================================

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldSerializeOutOfRangePages(String endpoint)
            throws Exception {

        stubPage(
                endpoint,
                8, 2, 3, 2,
                false, true, true
        );

        var result = mockMvc.perform(
                request(endpoint)
                        .param("page", "8")
                        .param("size", "2")
        );

        assertPage(
                result,
                8, 2, 3, 2,
                false, true, 0
        );

        verifyServiceCall(endpoint, 8, 2);
    }

    // ==========================================
    // Missing search tags: 2 executions
    // ==========================================

    @ParameterizedTest
    @MethodSource("searchEndpoints")
    void shouldRejectMissingSearchTag(String endpoint)
            throws Exception {

        assertBadRequest(
                get(endpoint),
                endpoint,
                "tag"
        );
    }

    // ==========================================
    // Invalid search tags: 6 executions
    // ==========================================

    private static Stream<Arguments> invalidSearchTags() {

        return searchEndpoints().flatMap(endpoint ->
                Stream.of(
                        Arguments.of(endpoint, "", "tag"),
                        Arguments.of(endpoint, "   ", "tag"),
                        Arguments.of(
                                endpoint,
                                "a".repeat(41),
                                null
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource("invalidSearchTags")
    void shouldRejectInvalidSearchTags(
            String endpoint,
            String tag,
            String errorField) throws Exception {

        assertBadRequest(
                get(endpoint).param("tag", tag),
                endpoint,
                errorField
        );
    }

    // ==========================================
    // Invalid owner IDs: 5 executions
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "0",
            "-1",
            "abc",
            "1.5",
            "9223372036854775808"
    })
    void shouldRejectInvalidOwnerIds(String ownerId)
            throws Exception {

        String endpoint =
                "/api/listings/by-owner/" + ownerId;

        assertBadRequest(
                get(endpoint),
                endpoint,
                "ownerId"
        );
    }

    // ==========================================
    // Nonexistent owner: 1 execution
    // ==========================================

    @Test
    void shouldReturn404ForNonexistentOwner()
            throws Exception {

        Long missingOwnerId = Long.MAX_VALUE;

        String endpoint =
                "/api/listings/by-owner/" + missingOwnerId;

        String message =
                "Organizer not found with ID: " + missingOwnerId;

        when(shiftService.findByOwnerId(
                missingOwnerId, 0, 10
        )).thenThrow(
                new OrganizerProfileNotFoundException(message)
        );

        mockMvc.perform(get(endpoint))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.path").value(endpoint))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors").isEmpty());

        verify(shiftService).findByOwnerId(
                missingOwnerId, 0, 10
        );

        verifyNoMoreInteractions(
                organizerService,
                shiftService
        );
    }
}
