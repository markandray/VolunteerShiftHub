package edu.sst.volunteershifthub.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DtoValidationTests {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private OrganizerProfileCreateRequest validOrganizerRequest() {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        request.setOrganizationName("River Cleanup Collective");
        request.setEmail("river-team@example.test");
        request.setMission("Organizes riverside cleanups");
        request.setCauses(List.of("environment"));

        return request;
    }

    private VolunteerShiftCreateRequest validShiftRequest() {

        VolunteerShiftCreateRequest request =
                new VolunteerShiftCreateRequest();

        request.setTitle("Riverside sorting shift");
        request.setDescription("Saturday 09:00 at the east entrance");
        request.setCauseTags(Set.of("cleanup"));
        request.setOwnerId(1L);

        return request;
    }

    private boolean hasViolation(Object dto, String field) {

        return validator.validate(dto)
                .stream()
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .startsWith(field));
    }

    // OrganizerProfile create tests

    @Test
    void shouldAcceptValidOrganizerCreateRequest() {

        assertTrue(
                validator.validate(validOrganizerRequest()).isEmpty()
        );
    }

    @Test
    void shouldRejectMissingOrganizerFields() {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        assertTrue(hasViolation(request, "organizationName"));
        assertTrue(hasViolation(request, "email"));
        assertTrue(hasViolation(request, "mission"));
        assertTrue(hasViolation(request, "causes"));
    }

    @Test
    void shouldRejectInvalidOrganizerEmail() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        request.setEmail("invalid-email");

        assertTrue(hasViolation(request, "email"));
    }

    @Test
    void shouldRejectBlankOrganizerName() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        request.setOrganizationName("   ");

        assertTrue(hasViolation(request, "organizationName"));
    }

    @Test
    void shouldRejectOversizedOrganizerName() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        request.setOrganizationName("a".repeat(256));

        assertTrue(hasViolation(request, "organizationName"));
    }

    @Test
    void shouldRejectBlankOrganizerCause() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        request.setCauses(List.of(""));

        assertTrue(hasViolation(request, "causes"));
    }

    @Test
    void shouldRejectNullOrganizerCause() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        List<String> causes = new ArrayList<>();
        causes.add(null);

        request.setCauses(causes);

        assertTrue(hasViolation(request, "causes"));
    }

    @Test
    void shouldAcceptEmptyOrganizerCauses() {

        OrganizerProfileCreateRequest request =
                validOrganizerRequest();

        request.setCauses(List.of());

        assertTrue(validator.validate(request).isEmpty());
    }

    // OrganizerProfile replace tests

    @Test
    void shouldAcceptCompleteOrganizerReplaceRequest() {

        OrganizerProfileReplaceRequest request =
                new OrganizerProfileReplaceRequest();

        request.setOrganizationName("River Cleanup Collective");
        request.setEmail("river-team@example.test");
        request.setMission("Updated mission");
        request.setCauses(List.of("environment"));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectIncompleteOrganizerReplaceRequest() {

        OrganizerProfileReplaceRequest request =
                new OrganizerProfileReplaceRequest();

        request.setMission("Updated mission");

        assertTrue(hasViolation(request, "organizationName"));
        assertTrue(hasViolation(request, "email"));
        assertTrue(hasViolation(request, "causes"));
    }

    // OrganizerProfile patch tests

    @Test
    void shouldAcceptPartialOrganizerPatchRequest() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setMission("Updated mission");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldAcceptOmittedOrganizerPatchFields() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectBlankOrganizerPatchMission() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setMission("   ");

        assertTrue(hasViolation(request, "mission"));
    }

    @Test
    void shouldRejectInvalidOrganizerPatchEmail() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setEmail("invalid-email");

        assertTrue(hasViolation(request, "email"));
    }

    @Test
    void shouldAcceptEmptyOrganizerPatchCauses() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setCauses(List.of());

        assertTrue(validator.validate(request).isEmpty());
    }

    // VolunteerShift create tests

    @Test
    void shouldAcceptValidShiftCreateRequest() {

        assertTrue(
                validator.validate(validShiftRequest()).isEmpty()
        );
    }

    @Test
    void shouldRejectMissingShiftFields() {

        VolunteerShiftCreateRequest request =
                new VolunteerShiftCreateRequest();

        assertTrue(hasViolation(request, "title"));
        assertTrue(hasViolation(request, "description"));
        assertTrue(hasViolation(request, "causeTags"));
        assertTrue(hasViolation(request, "ownerId"));
    }

    @Test
    void shouldRejectZeroOwnerId() {

        VolunteerShiftCreateRequest request =
                validShiftRequest();

        request.setOwnerId(0L);

        assertTrue(hasViolation(request, "ownerId"));
    }

    @Test
    void shouldRejectNegativeOwnerId() {

        VolunteerShiftCreateRequest request =
                validShiftRequest();

        request.setOwnerId(-1L);

        assertTrue(hasViolation(request, "ownerId"));
    }

    @Test
    void shouldRejectBlankShiftTitle() {

        VolunteerShiftCreateRequest request =
                validShiftRequest();

        request.setTitle("   ");

        assertTrue(hasViolation(request, "title"));
    }

    @Test
    void shouldRejectBlankShiftTag() {

        VolunteerShiftCreateRequest request =
                validShiftRequest();

        request.setCauseTags(Set.of(""));

        assertTrue(hasViolation(request, "causeTags"));
    }

    @Test
    void shouldAcceptEmptyShiftTags() {

        VolunteerShiftCreateRequest request =
                validShiftRequest();

        request.setCauseTags(Set.of());

        assertTrue(validator.validate(request).isEmpty());
    }

    // VolunteerShift replace tests

    @Test
    void shouldAcceptCompleteShiftReplaceRequest() {

        VolunteerShiftReplaceRequest request =
                new VolunteerShiftReplaceRequest();

        request.setTitle("Updated shift");
        request.setDescription("Sunday at the main entrance");
        request.setCauseTags(Set.of("cleanup"));
        request.setOwnerId(1L);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectIncompleteShiftReplaceRequest() {

        VolunteerShiftReplaceRequest request =
                new VolunteerShiftReplaceRequest();

        request.setTitle("Updated shift");

        assertTrue(hasViolation(request, "description"));
        assertTrue(hasViolation(request, "causeTags"));
        assertTrue(hasViolation(request, "ownerId"));
    }

    // VolunteerShift patch tests

    @Test
    void shouldAcceptPartialShiftPatchRequest() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setDescription("Updated meeting details");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldAcceptNullShiftPatchFields() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setOwnerId(null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectNegativeShiftPatchOwnerId() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setOwnerId(-1L);

        assertTrue(hasViolation(request, "ownerId"));
    }

    @Test
    void shouldRejectBlankShiftPatchDescription() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setDescription("   ");

        assertTrue(hasViolation(request, "description"));
    }

    @Test
    void shouldAcceptEmptyShiftPatchTags() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setCauseTags(Set.of());

        assertTrue(validator.validate(request).isEmpty());
    }

    // Response DTO tests

    @Test
    void shouldProtectOrganizerResponseCauses() {

        Set<String> causes = new HashSet<>();
        causes.add("environment");

        OrganizerProfileResponse response =
                new OrganizerProfileResponse(
                        1L,
                        "River Cleanup Collective",
                        "river-team@example.test",
                        "Organizes riverside cleanups",
                        causes
                );

        causes.add("education");

        assertEquals(1L, response.getId());

        assertEquals(
                Set.of("environment"),
                response.getCauses()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.getCauses().add("health")
        );
    }

    @Test
    void shouldProtectShiftResponseTags() {

        Set<String> tags = new HashSet<>();
        tags.add("cleanup");

        VolunteerShiftResponse response =
                new VolunteerShiftResponse(
                        1L,
                        "Riverside sorting shift",
                        "Saturday at the east entrance",
                        tags,
                        2L
                );

        tags.add("education");

        assertEquals(1L, response.getId());
        assertEquals(2L, response.getOwnerId());

        assertEquals(
                Set.of("cleanup"),
                response.getCauseTags()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.getCauseTags().add("health")
        );
    }
}
