package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrganizerProfileServiceIntegrationTests {

    @Autowired
    private OrganizerProfileService organizerService;

    @Autowired
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdOrganizerIds =
            new ArrayList<>();

    private static final Long MISSING_ID = Long.MAX_VALUE;

    @BeforeEach
    void verifyTestDatabase() {

        String database = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals(
                "volunteershifthub_test",
                database,
                "Integration tests must use the isolated test database"
        );
    }

    @AfterEach
    void cleanUpTestData() {

        String database = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals("volunteershifthub_test", database);

        for (Long id : createdOrganizerIds) {
            organizerRepository.deleteById(id);
        }

        createdOrganizerIds.clear();
    }

    private String uniqueEmail() {

        return "lab03-" + UUID.randomUUID()
                + "@example.test";
    }

    private OrganizerProfileCreateRequest createRequest(
            String email) {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        request.setOrganizationName("River Cleanup Collective");
        request.setEmail(email);
        request.setMission("Organizes community cleanup activities");
        request.setCauses(List.of("environment", "community"));

        return request;
    }

    private OrganizerProfileReplaceRequest replaceRequest(
            String email) {

        OrganizerProfileReplaceRequest request =
                new OrganizerProfileReplaceRequest();

        request.setOrganizationName("Updated Organizer");
        request.setEmail(email);
        request.setMission("Updated community mission");
        request.setCauses(List.of("education"));

        return request;
    }

    private OrganizerProfileResponse createOrganizer(
            String email) {

        OrganizerProfileResponse response =
                organizerService.create(createRequest(email));

        createdOrganizerIds.add(response.getId());

        return response;
    }

    private void assertSameOrganizer(
            OrganizerProfileResponse expected,
            OrganizerProfileResponse actual) {

        assertAll(
                () -> assertEquals(
                        expected.getId(), actual.getId()),

                () -> assertEquals(
                        expected.getOrganizationName(),
                        actual.getOrganizationName()),

                () -> assertEquals(
                        expected.getEmail(), actual.getEmail()),

                () -> assertEquals(
                        expected.getMission(), actual.getMission()),

                () -> assertEquals(
                        expected.getCauses(), actual.getCauses())
        );
    }

    @Test
    void shouldCreateAndPersistOrganizer() {

        OrganizerProfileResponse created =
                createOrganizer(uniqueEmail());

        assertNotNull(created.getId());

        OrganizerProfileResponse persisted =
                organizerService.findById(created.getId());

        assertSameOrganizer(created, persisted);

        assertEquals(
                "River Cleanup Collective",
                persisted.getOrganizationName()
        );

        assertEquals(
                Set.of("environment", "community"),
                persisted.getCauses()
        );
    }

    @Test
    void shouldNormalizeEmailBeforeSaving() {

        String email = uniqueEmail();

        OrganizerProfileResponse created =
                createOrganizer(
                        "  " + email.toUpperCase(
                                java.util.Locale.ROOT) + "  "
                );

        assertEquals(email, created.getEmail());

        assertEquals(
                email,
                organizerService.findById(
                        created.getId()).getEmail()
        );
    }

    @Test
    void shouldRejectDuplicateEmail() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        long countBefore = organizerRepository.count();

        assertThrows(
                DuplicateOrganizerProfileEmailException.class,
                () -> createOrganizer(original.getEmail())
        );

        assertEquals(
                countBefore,
                organizerRepository.count()
        );

        assertSameOrganizer(
                original,
                organizerService.findById(original.getId())
        );
    }

    @Test
    void shouldRejectCaseInsensitiveDuplicateEmail() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        long countBefore = organizerRepository.count();

        assertThrows(
                DuplicateOrganizerProfileEmailException.class,
                () -> createOrganizer(
                        original.getEmail().toUpperCase(
                                java.util.Locale.ROOT))
        );

        assertEquals(
                countBefore,
                organizerRepository.count()
        );
    }

    @Test
    void shouldRejectDuplicateEmailDuringReplace() {

        OrganizerProfileResponse first =
                createOrganizer(uniqueEmail());

        OrganizerProfileResponse second =
                createOrganizer(uniqueEmail());

        OrganizerProfileReplaceRequest request =
                replaceRequest(second.getEmail());

        assertThrows(
                DuplicateOrganizerProfileEmailException.class,
                () -> organizerService.replace(
                        first.getId(), request)
        );

        assertSameOrganizer(
                first,
                organizerService.findById(first.getId())
        );

        assertSameOrganizer(
                second,
                organizerService.findById(second.getId())
        );
    }

    @Test
    void shouldRejectDuplicateEmailDuringPatch() {

        OrganizerProfileResponse first =
                createOrganizer(uniqueEmail());

        OrganizerProfileResponse second =
                createOrganizer(uniqueEmail());

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setEmail(second.getEmail());
        request.setOrganizationName("Rejected Name");
        request.setMission("Rejected mission update");
        request.setCauses(List.of("education"));

        assertThrows(
                DuplicateOrganizerProfileEmailException.class,
                () -> organizerService.patch(
                        first.getId(), request)
        );

        assertSameOrganizer(
                first,
                organizerService.findById(first.getId())
        );

        assertSameOrganizer(
                second,
                organizerService.findById(second.getId())
        );
    }

    @Test
    void shouldAllowReplaceWithOwnEmail() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        OrganizerProfileResponse updated =
                organizerService.replace(
                        original.getId(),
                        replaceRequest(original.getEmail())
                );

        assertEquals(original.getId(), updated.getId());
        assertEquals(original.getEmail(), updated.getEmail());

        assertEquals(
                "Updated Organizer",
                updated.getOrganizationName()
        );

        assertEquals(
                "Updated community mission",
                updated.getMission()
        );

        assertEquals(
                Set.of("education"),
                updated.getCauses()
        );

        assertSameOrganizer(
                updated,
                organizerService.findById(updated.getId())
        );
    }

    @Test
    void shouldAllowPatchWithOwnEmail() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setEmail(
                original.getEmail().toUpperCase(
                        java.util.Locale.ROOT)
        );

        request.setMission("Updated organizer mission");

        OrganizerProfileResponse updated =
                organizerService.patch(
                        original.getId(), request);

        assertEquals(original.getEmail(), updated.getEmail());

        assertEquals(
                "Updated organizer mission",
                updated.getMission()
        );

        assertEquals(
                original.getOrganizationName(),
                updated.getOrganizationName()
        );

        assertEquals(
                original.getCauses(),
                updated.getCauses()
        );

        assertSameOrganizer(
                updated,
                organizerService.findById(updated.getId())
        );
    }

    @Test
    void shouldRejectMissingOrganizerDuringFind() {

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> organizerService.findById(MISSING_ID)
        );
    }

    @Test
    void shouldRejectMissingOrganizerDuringReplace() {

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> organizerService.replace(
                        MISSING_ID,
                        replaceRequest(uniqueEmail())
                )
        );
    }

    @Test
    void shouldRejectMissingOrganizerDuringPatch() {

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setMission("Updated organizer mission");

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> organizerService.patch(
                        MISSING_ID, request)
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidOrganizerId(Long id) {

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.findById(id)
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   "})
    void shouldRejectInvalidSearchTag(String tag) {

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.searchByTag(tag, 0, 10)
        );
    }

    @Test
    void shouldRejectOversizedSearchTag() {

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.searchByTag("a".repeat(41), 0, 10)
        );
    }

    @Test
    void shouldFindOrganizerUsingTrimmedTag() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        assertTrue(
                organizerService.searchByTag("  ENVIRONMENT  ", 0, 100).getContent()
                        .stream()
                        .anyMatch(result ->
                                result.getId().equals(
                                        original.getId()))
        );
    }

    @Test
    void shouldPreserveAllFieldsForEmptyPatch() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        OrganizerProfileResponse updated =
                organizerService.patch(
                        original.getId(),
                        new OrganizerProfilePatchRequest()
                );

        assertSameOrganizer(original, updated);

        assertSameOrganizer(
                original,
                organizerService.findById(original.getId())
        );
    }

    @Test
    void shouldClearCausesUsingEmptyArray() {

        OrganizerProfileResponse original =
                createOrganizer(uniqueEmail());

        OrganizerProfilePatchRequest request =
                new OrganizerProfilePatchRequest();

        request.setCauses(List.of());

        OrganizerProfileResponse updated =
                organizerService.patch(
                        original.getId(), request);

        assertTrue(updated.getCauses().isEmpty());

        OrganizerProfileResponse persisted =
                organizerService.findById(original.getId());

        assertTrue(persisted.getCauses().isEmpty());

        assertEquals(
                original.getEmail(), persisted.getEmail());

        assertEquals(
                original.getOrganizationName(),
                persisted.getOrganizationName());

        assertEquals(
                original.getMission(), persisted.getMission());
    }

    @Test
    void shouldRejectMissingEmailAtServiceLevel() {

        OrganizerProfileCreateRequest request =
                createRequest(uniqueEmail());

        request.setEmail(null);

        long countBefore = organizerRepository.count();

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.create(request)
        );

        assertEquals(
                countBefore,
                organizerRepository.count()
        );
    }
}
