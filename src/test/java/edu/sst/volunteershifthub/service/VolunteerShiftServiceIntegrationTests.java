package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;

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
class VolunteerShiftServiceIntegrationTests {

    @Autowired
    private VolunteerShiftService shiftService;

    @Autowired
    private OrganizerProfileService organizerService;

    @Autowired
    private VolunteerShiftRepository shiftRepository;

    @Autowired
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdShiftIds =
            new ArrayList<>();

    private final List<Long> createdOrganizerIds =
            new ArrayList<>();

    private static final Long MISSING_ID = Long.MAX_VALUE;

    @BeforeEach
    void verifyTestDatabase() {

        assertEquals(
                "volunteershifthub_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                ),
                "Integration tests must use the isolated test database"
        );
    }

    @AfterEach
    void cleanUpTestData() {

        verifyTestDatabase();

        for (Long id : createdShiftIds) {
            shiftRepository.deleteById(id);
        }

        for (Long id : createdOrganizerIds) {
            organizerRepository.deleteById(id);
        }

        createdShiftIds.clear();
        createdOrganizerIds.clear();
    }

    private Long createOrganizer() {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        request.setOrganizationName("Community Volunteer Group");

        request.setEmail(
                "lab03-" + UUID.randomUUID() + "@example.test"
        );

        request.setMission("Organizes community volunteer activities");
        request.setCauses(List.of("environment"));

        Long id = organizerService.create(request).getId();

        createdOrganizerIds.add(id);

        return id;
    }

    private VolunteerShiftCreateRequest createRequest(
            Long ownerId) {

        VolunteerShiftCreateRequest request =
                new VolunteerShiftCreateRequest();

        request.setTitle("Riverside Cleanup");
        request.setDescription("Saturday at the east entrance");
        request.setCauseTags(List.of("cleanup", "environment"));
        request.setOwnerId(ownerId);

        return request;
    }

    private VolunteerShiftReplaceRequest replaceRequest(
            Long ownerId) {

        VolunteerShiftReplaceRequest request =
                new VolunteerShiftReplaceRequest();

        request.setTitle("Updated Volunteer Shift");
        request.setDescription("Sunday at the community center");
        request.setCauseTags(List.of("education"));
        request.setOwnerId(ownerId);

        return request;
    }

    private VolunteerShiftResponse createShift(Long ownerId) {

        VolunteerShiftResponse response =
                shiftService.create(createRequest(ownerId));

        createdShiftIds.add(response.getId());

        return response;
    }

    private void assertSameShift(
            VolunteerShiftResponse expected,
            VolunteerShiftResponse actual) {

        assertAll(
                () -> assertEquals(
                        expected.getId(), actual.getId()),

                () -> assertEquals(
                        expected.getTitle(), actual.getTitle()),

                () -> assertEquals(
                        expected.getDescription(),
                        actual.getDescription()),

                () -> assertEquals(
                        expected.getCauseTags(),
                        actual.getCauseTags()),

                () -> assertEquals(
                        expected.getOwnerId(),
                        actual.getOwnerId())
        );
    }

    @Test
    void shouldCreateAndPersistShift() {

        Long ownerId = createOrganizer();

        VolunteerShiftResponse created =
                createShift(ownerId);

        assertNotNull(created.getId());

        assertEquals(ownerId, created.getOwnerId());

        assertEquals(
                Set.of("cleanup", "environment"),
                created.getCauseTags()
        );

        assertSameShift(
                created,
                shiftService.findById(created.getId())
        );
    }

    @Test
    void shouldNormalizeShiftFields() {

        Long ownerId = createOrganizer();

        VolunteerShiftCreateRequest request =
                createRequest(ownerId);

        request.setTitle("  Riverside Cleanup  ");
        request.setDescription("  Saturday morning cleanup  ");

        request.setCauseTags(
                List.of(" CLEANUP ", "Cleanup", " Environment ")
        );

        VolunteerShiftResponse created =
                shiftService.create(request);

        createdShiftIds.add(created.getId());

        assertEquals("Riverside Cleanup", created.getTitle());

        assertEquals(
                "Saturday morning cleanup",
                created.getDescription()
        );

        assertEquals(
                Set.of("cleanup", "environment"),
                created.getCauseTags()
        );

        assertSameShift(
                created,
                shiftService.findById(created.getId())
        );
    }

    @Test
    void shouldRejectCreateWithMissingOwner() {

        long countBefore = shiftRepository.count();

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> createShift(MISSING_ID)
        );

        assertEquals(countBefore, shiftRepository.count());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectCreateWithInvalidOwner(Long ownerId) {

        long countBefore = shiftRepository.count();

        assertThrows(
                InvalidRequestException.class,
                () -> createShift(ownerId)
        );

        assertEquals(countBefore, shiftRepository.count());
    }

    @Test
    void shouldRejectMissingShiftDuringFind() {

        assertThrows(
                VolunteerShiftNotFoundException.class,
                () -> shiftService.findById(MISSING_ID)
        );
    }

    @Test
    void shouldRejectMissingShiftDuringReplace() {

        Long ownerId = createOrganizer();

        assertThrows(
                VolunteerShiftNotFoundException.class,
                () -> shiftService.replace(
                        MISSING_ID,
                        replaceRequest(ownerId)
                )
        );
    }

    @Test
    void shouldRejectMissingShiftDuringPatch() {

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setTitle("Updated Shift");

        assertThrows(
                VolunteerShiftNotFoundException.class,
                () -> shiftService.patch(MISSING_ID, request)
        );
    }

    @Test
    void shouldPreserveShiftWhenReplaceOwnerIsMissing() {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        long countBefore = shiftRepository.count();

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> shiftService.replace(
                        original.getId(),
                        replaceRequest(MISSING_ID)
                )
        );

        assertEquals(countBefore, shiftRepository.count());

        assertSameShift(
                original,
                shiftService.findById(original.getId())
        );
    }

    @Test
    void shouldPreserveShiftWhenPatchOwnerIsMissing() {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setOwnerId(MISSING_ID);
        request.setTitle("Rejected Shift Title");
        request.setDescription("Rejected description update");
        request.setCauseTags(List.of("education"));

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> shiftService.patch(
                        original.getId(), request)
        );

        assertSameShift(
                original,
                shiftService.findById(original.getId())
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void shouldPreserveShiftWhenPatchOwnerIsInvalid(
            Long ownerId) {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setOwnerId(ownerId);
        request.setTitle("Rejected Shift Title");

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.patch(
                        original.getId(), request)
        );

        assertSameShift(
                original,
                shiftService.findById(original.getId())
        );
    }

    @Test
    void shouldReplaceShiftSuccessfully() {

        Long firstOwner = createOrganizer();
        Long secondOwner = createOrganizer();

        VolunteerShiftResponse original =
                createShift(firstOwner);

        VolunteerShiftResponse updated =
                shiftService.replace(
                        original.getId(),
                        replaceRequest(secondOwner)
                );

        assertEquals(original.getId(), updated.getId());
        assertEquals(secondOwner, updated.getOwnerId());

        assertEquals(
                "Updated Volunteer Shift",
                updated.getTitle()
        );

        assertEquals(
                "Sunday at the community center",
                updated.getDescription()
        );

        assertEquals(
                Set.of("education"),
                updated.getCauseTags()
        );

        assertSameShift(
                updated,
                shiftService.findById(updated.getId())
        );
    }

    @Test
    void shouldChangeOwnerUsingPatch() {

        Long firstOwner = createOrganizer();
        Long secondOwner = createOrganizer();

        VolunteerShiftResponse original =
                createShift(firstOwner);

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setOwnerId(secondOwner);

        VolunteerShiftResponse updated =
                shiftService.patch(original.getId(), request);

        assertEquals(secondOwner, updated.getOwnerId());
        assertEquals(original.getTitle(), updated.getTitle());

        assertEquals(
                original.getDescription(),
                updated.getDescription()
        );

        assertEquals(
                original.getCauseTags(),
                updated.getCauseTags()
        );

        assertSameShift(
                updated,
                shiftService.findById(updated.getId())
        );

        assertTrue(
                shiftService.findByOwnerId(firstOwner, 0, 100).getContent().isEmpty()
        );

        assertTrue(
                shiftService.findByOwnerId(secondOwner, 0, 100).getContent()
                        .stream()
                        .anyMatch(shift ->
                                shift.getId().equals(updated.getId()))
        );
    }

    @Test
    void shouldRejectSearchByMissingOwner() {

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> shiftService.findByOwnerId(MISSING_ID, 0, 10)
        );
    }

    @Test
    void shouldReturnEmptyForExistingOwnerWithoutShifts() {

        Long ownerId = createOrganizer();

        assertTrue(
                shiftService.findByOwnerId(ownerId, 0, 100).getContent().isEmpty()
        );
    }

    @Test
    void shouldFindOnlyShiftsBelongingToRequestedOwner() {

        Long firstOwner = createOrganizer();
        Long secondOwner = createOrganizer();

        VolunteerShiftResponse first = createShift(firstOwner);
        VolunteerShiftResponse second = createShift(firstOwner);

        createShift(secondOwner);

        List<VolunteerShiftResponse> results =
                shiftService.findByOwnerId(firstOwner, 0, 100).getContent();

        assertEquals(2, results.size());

        assertTrue(results.stream().allMatch(
                shift -> firstOwner.equals(shift.getOwnerId())
        ));

        assertEquals(
                Set.of(first.getId(), second.getId()),
                Set.copyOf(results.stream()
                        .map(VolunteerShiftResponse::getId)
                        .toList())
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidShiftId(Long id) {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.findById(id)
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidOwnerSearchId(Long ownerId) {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.findByOwnerId(ownerId, 0, 10)
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   "})
    void shouldRejectInvalidSearchTag(String tag) {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.searchByTag(tag, 0, 10)
        );
    }

    @Test
    void shouldRejectOversizedSearchTag() {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.searchByTag("a".repeat(41), 0, 10)
        );
    }

    @Test
    void shouldFindShiftUsingTrimmedTag() {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        assertTrue(
                shiftService.searchByTag("  CLEANUP  ", 0, 100).getContent()
                        .stream()
                        .anyMatch(shift ->
                                shift.getId().equals(original.getId()))
        );
    }

    @Test
    void shouldPreserveAllFieldsForEmptyPatch() {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        VolunteerShiftResponse updated =
                shiftService.patch(
                        original.getId(),
                        new VolunteerShiftPatchRequest()
                );

        assertSameShift(original, updated);

        assertSameShift(
                original,
                shiftService.findById(original.getId())
        );
    }

    @Test
    void shouldClearCauseTagsUsingEmptyArray() {

        VolunteerShiftResponse original =
                createShift(createOrganizer());

        VolunteerShiftPatchRequest request =
                new VolunteerShiftPatchRequest();

        request.setCauseTags(List.of());

        VolunteerShiftResponse updated =
                shiftService.patch(original.getId(), request);

        assertTrue(updated.getCauseTags().isEmpty());

        VolunteerShiftResponse persisted =
                shiftService.findById(original.getId());

        assertTrue(persisted.getCauseTags().isEmpty());

        assertEquals(original.getId(), persisted.getId());
        assertEquals(original.getTitle(), persisted.getTitle());

        assertEquals(
                original.getDescription(),
                persisted.getDescription()
        );

        assertEquals(
                original.getOwnerId(),
                persisted.getOwnerId()
        );
    }
}
