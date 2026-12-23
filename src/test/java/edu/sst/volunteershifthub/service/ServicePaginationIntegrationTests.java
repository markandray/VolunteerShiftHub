package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;

import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;

import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ServicePaginationIntegrationTests {

    @Autowired
    private OrganizerProfileService organizerService;

    @Autowired
    private VolunteerShiftService shiftService;

    @Autowired
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private VolunteerShiftRepository shiftRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void verifyIsolatedDatabase() {

        assertEquals(
                "volunteershifthub_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                ),
                "Pagination tests must use the isolated test database"
        );

        assertEquals(0L, organizerRepository.count());
        assertEquals(0L, shiftRepository.count());
    }

    private OrganizerProfileResponse createOrganizer(
            String name, String... causes) {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        request.setOrganizationName(name);
        request.setEmail(
                "pagination-" + UUID.randomUUID() + "@example.test"
        );
        request.setMission(
                "Organizes community volunteer activities"
        );
        request.setCauses(List.of(causes));

        return organizerService.create(request);
    }

    private VolunteerShiftResponse createShift(
            String title, Long ownerId, String... tags) {

        VolunteerShiftCreateRequest request =
                new VolunteerShiftCreateRequest();

        request.setTitle(title);
        request.setDescription(
                "Saturday at the community center"
        );
        request.setOwnerId(ownerId);
        request.setCauseTags(List.of(tags));

        return shiftService.create(request);
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }

    private void assertOrganizerPage(
            OrganizerProfilePageResponse result,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            List<Long> expectedIds) {

        assertAll(
                () -> assertEquals(page, result.getPage()),
                () -> assertEquals(size, result.getSize()),
                () -> assertEquals(
                        totalElements, result.getTotalElements()
                ),
                () -> assertEquals(
                        totalPages, result.getTotalPages()
                ),
                () -> assertEquals(first, result.isFirst()),
                () -> assertEquals(last, result.isLast()),
                () -> assertEquals(
                        expectedIds,
                        result.getContent().stream()
                                .map(OrganizerProfileResponse::getId)
                                .toList()
                )
        );
    }

    private void assertShiftPage(
            VolunteerShiftPageResponse result,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            List<Long> expectedIds) {

        assertAll(
                () -> assertEquals(page, result.getPage()),
                () -> assertEquals(size, result.getSize()),
                () -> assertEquals(
                        totalElements, result.getTotalElements()
                ),
                () -> assertEquals(
                        totalPages, result.getTotalPages()
                ),
                () -> assertEquals(first, result.isFirst()),
                () -> assertEquals(last, result.isLast()),
                () -> assertEquals(
                        expectedIds,
                        result.getContent().stream()
                                .map(VolunteerShiftResponse::getId)
                                .toList()
                )
        );
    }

    private void assertSameOrganizer(
            OrganizerProfileResponse expected,
            OrganizerProfileResponse actual) {

        assertAll(
                () -> assertEquals(
                        expected.getId(), actual.getId()
                ),
                () -> assertEquals(
                        expected.getOrganizationName(),
                        actual.getOrganizationName()
                ),
                () -> assertEquals(
                        expected.getEmail(), actual.getEmail()
                ),
                () -> assertEquals(
                        expected.getMission(), actual.getMission()
                ),
                () -> assertEquals(
                        expected.getCauses(), actual.getCauses()
                )
        );
    }

    private void assertSameShift(
            VolunteerShiftResponse expected,
            VolunteerShiftResponse actual) {

        assertAll(
                () -> assertEquals(
                        expected.getId(), actual.getId()
                ),
                () -> assertEquals(
                        expected.getTitle(), actual.getTitle()
                ),
                () -> assertEquals(
                        expected.getDescription(),
                        actual.getDescription()
                ),
                () -> assertEquals(
                        expected.getCauseTags(), actual.getCauseTags()
                ),
                () -> assertEquals(
                        expected.getOwnerId(), actual.getOwnerId()
                )
        );
    }

    // ==========================================
    // Organizer listing pagination
    // ==========================================

    @Test
    void shouldMapOrganizerPagesToResponseDtos() {

        var first = createOrganizer(
                "Organizer One", "environment"
        );

        var second = createOrganizer(
                "Organizer Two", "education"
        );

        var third = createOrganizer(
                "Organizer Three", "community"
        );

        var fourth = createOrganizer(
                "Organizer Four", "health"
        );

        var fifth = createOrganizer(
                "Organizer Five", "environment"
        );

        flushAndClear();

        var page0 = organizerService.findAll(0, 2);
        var page1 = organizerService.findAll(1, 2);
        var page2 = organizerService.findAll(2, 2);

        assertOrganizerPage(
                page0, 0, 2, 5, 3, true, false,
                List.of(first.getId(), second.getId())
        );

        assertOrganizerPage(
                page1, 1, 2, 5, 3, false, false,
                List.of(third.getId(), fourth.getId())
        );

        assertOrganizerPage(
                page2, 2, 2, 5, 3, false, true,
                List.of(fifth.getId())
        );

        assertSameOrganizer(first, page0.getContent().get(0));
        assertSameOrganizer(second, page0.getContent().get(1));
        assertSameOrganizer(third, page1.getContent().get(0));
        assertSameOrganizer(fourth, page1.getContent().get(1));
        assertSameOrganizer(fifth, page2.getContent().get(0));
    }

    @Test
    void shouldReturnEmptyOrganizerPagesWithBothFlagsTrue() {

        assertOrganizerPage(
                organizerService.findAll(0, 10),
                0, 10, 0, 0, true, true, List.of()
        );

        assertOrganizerPage(
                organizerService.findAll(5, 10),
                5, 10, 0, 0, true, true, List.of()
        );
    }

    @Test
    void shouldPreserveOrganizerTotalsForOutOfRangePage() {

        createOrganizer("Organizer One", "environment");
        createOrganizer("Organizer Two", "education");
        createOrganizer("Organizer Three", "community");

        flushAndClear();

        assertOrganizerPage(
                organizerService.findAll(5, 2),
                5, 2, 3, 2, false, true, List.of()
        );
    }

    // ==========================================
    // Organizer tag search pagination
    // ==========================================

    @Test
    void shouldMapFilteredOrganizerPages() {

        var first = createOrganizer(
                "Organizer One", "environment", "Environment"
        );

        createOrganizer("Organizer Two", "education");

        var third = createOrganizer(
                "Organizer Three", "ENVIRONMENT"
        );

        createOrganizer("Organizer Four", "health");

        var fifth = createOrganizer(
                "Organizer Five", "environment"
        );

        flushAndClear();

        var page0 = organizerService.searchByTag(
                "  ENVIRONMENT  ", 0, 2
        );

        var page1 = organizerService.searchByTag(
                "environment", 1, 2
        );

        assertOrganizerPage(
                page0, 0, 2, 3, 2, true, false,
                List.of(first.getId(), third.getId())
        );

        assertOrganizerPage(
                page1, 1, 2, 3, 2, false, true,
                List.of(fifth.getId())
        );

        assertSameOrganizer(first, page0.getContent().get(0));
        assertSameOrganizer(third, page0.getContent().get(1));
        assertSameOrganizer(fifth, page1.getContent().get(0));
    }

    @Test
    void shouldReturnEmptyOrganizerSearchWithBothFlagsTrue() {

        createOrganizer(
                "Environment Organizer", "environment"
        );

        flushAndClear();

        assertOrganizerPage(
                organizerService.searchByTag("education", 0, 2),
                0, 2, 0, 0, true, true, List.of()
        );

        assertOrganizerPage(
                organizerService.searchByTag("education", 5, 2),
                5, 2, 0, 0, true, true, List.of()
        );
    }

    @Test
    void shouldPreserveFilteredOrganizerTotals() {

        createOrganizer(
                "Organizer One", "environment", "Environment"
        );

        createOrganizer("Organizer Two", "education");
        createOrganizer("Organizer Three", "environment");

        flushAndClear();

        assertOrganizerPage(
                organizerService.searchByTag("environment", 4, 1),
                4, 1, 2, 2, false, true, List.of()
        );
    }

    // ==========================================
    // Volunteer shift listing pagination
    // ==========================================

    @Test
    void shouldMapShiftPagesToResponseDtos() {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        var first = createShift(
                "First Shift", ownerId, "cleanup"
        );

        var second = createShift(
                "Second Shift", ownerId, "education"
        );

        var third = createShift(
                "Third Shift", ownerId, "cleanup"
        );

        var fourth = createShift(
                "Fourth Shift", ownerId, "health"
        );

        var fifth = createShift(
                "Fifth Shift", ownerId, "community"
        );

        flushAndClear();

        var page0 = shiftService.findAll(0, 2);
        var page1 = shiftService.findAll(1, 2);
        var page2 = shiftService.findAll(2, 2);

        assertShiftPage(
                page0, 0, 2, 5, 3, true, false,
                List.of(first.getId(), second.getId())
        );

        assertShiftPage(
                page1, 1, 2, 5, 3, false, false,
                List.of(third.getId(), fourth.getId())
        );

        assertShiftPage(
                page2, 2, 2, 5, 3, false, true,
                List.of(fifth.getId())
        );

        assertSameShift(first, page0.getContent().get(0));
        assertSameShift(second, page0.getContent().get(1));
        assertSameShift(third, page1.getContent().get(0));
        assertSameShift(fourth, page1.getContent().get(1));
        assertSameShift(fifth, page2.getContent().get(0));
    }

    @Test
    void shouldReturnEmptyShiftPagesWithBothFlagsTrue() {

        assertShiftPage(
                shiftService.findAll(0, 10),
                0, 10, 0, 0, true, true, List.of()
        );

        assertShiftPage(
                shiftService.findAll(5, 10),
                5, 10, 0, 0, true, true, List.of()
        );
    }

    @Test
    void shouldPreserveShiftTotalsForOutOfRangePage() {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        createShift("First Shift", ownerId, "cleanup");
        createShift("Second Shift", ownerId, "education");
        createShift("Third Shift", ownerId, "community");

        flushAndClear();

        assertShiftPage(
                shiftService.findAll(5, 2),
                5, 2, 3, 2, false, true, List.of()
        );
    }

    // ==========================================
    // Volunteer shift tag search pagination
    // ==========================================

    @Test
    void shouldMapFilteredShiftPages() {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        var first = createShift(
                "First Shift", ownerId, "cleanup", "Cleanup"
        );

        createShift("Second Shift", ownerId, "education");

        var third = createShift(
                "Third Shift", ownerId, "CLEANUP"
        );

        createShift("Fourth Shift", ownerId, "health");

        var fifth = createShift(
                "Fifth Shift", ownerId, "cleanup"
        );

        flushAndClear();

        var page0 = shiftService.searchByTag(
                "  CLEANUP  ", 0, 2
        );

        var page1 = shiftService.searchByTag(
                "cleanup", 1, 2
        );

        assertShiftPage(
                page0, 0, 2, 3, 2, true, false,
                List.of(first.getId(), third.getId())
        );

        assertShiftPage(
                page1, 1, 2, 3, 2, false, true,
                List.of(fifth.getId())
        );

        assertSameShift(first, page0.getContent().get(0));
        assertSameShift(third, page0.getContent().get(1));
        assertSameShift(fifth, page1.getContent().get(0));
    }

    @Test
    void shouldReturnEmptyShiftSearchWithBothFlagsTrue() {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        createShift("Cleanup Shift", ownerId, "cleanup");

        flushAndClear();

        assertShiftPage(
                shiftService.searchByTag("education", 0, 2),
                0, 2, 0, 0, true, true, List.of()
        );

        assertShiftPage(
                shiftService.searchByTag("education", 5, 2),
                5, 2, 0, 0, true, true, List.of()
        );
    }

    @Test
    void shouldPreserveFilteredShiftTotals() {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        createShift("First Shift", ownerId, "cleanup");
        createShift("Second Shift", ownerId, "education");
        createShift("Third Shift", ownerId, "cleanup");

        flushAndClear();

        assertShiftPage(
                shiftService.searchByTag("cleanup", 4, 1),
                4, 1, 2, 2, false, true, List.of()
        );
    }

    // ==========================================
    // Owner-specific pagination
    // ==========================================

    @Test
    void shouldMapOnlyRequestedOwnersShifts() {

        Long firstOwner = createOrganizer(
                "First Organizer", "environment"
        ).getId();

        Long secondOwner = createOrganizer(
                "Second Organizer", "education"
        ).getId();

        var first = createShift(
                "First Shift", firstOwner, "cleanup"
        );

        createShift("Second Shift", secondOwner, "education");

        var third = createShift(
                "Third Shift", firstOwner, "cleanup"
        );

        createShift("Fourth Shift", secondOwner, "education");

        var fifth = createShift(
                "Fifth Shift", firstOwner, "cleanup"
        );

        flushAndClear();

        var page0 = shiftService.findByOwnerId(firstOwner, 0, 2);
        var page1 = shiftService.findByOwnerId(firstOwner, 1, 2);

        assertShiftPage(
                page0, 0, 2, 3, 2, true, false,
                List.of(first.getId(), third.getId())
        );

        assertShiftPage(
                page1, 1, 2, 3, 2, false, true,
                List.of(fifth.getId())
        );

        assertSameShift(first, page0.getContent().get(0));
        assertSameShift(third, page0.getContent().get(1));
        assertSameShift(fifth, page1.getContent().get(0));
    }

    @Test
    void shouldReturnEmptyPageForOwnerWithoutShifts() {

        Long firstOwner = createOrganizer(
                "First Organizer", "environment"
        ).getId();

        Long secondOwner = createOrganizer(
                "Second Organizer", "education"
        ).getId();

        createShift("Education Shift", secondOwner, "education");

        flushAndClear();

        assertShiftPage(
                shiftService.findByOwnerId(firstOwner, 0, 10),
                0, 10, 0, 0, true, true, List.of()
        );

        assertShiftPage(
                shiftService.findByOwnerId(firstOwner, 5, 10),
                5, 10, 0, 0, true, true, List.of()
        );
    }

    @Test
    void shouldRejectNonexistentOwnerInsteadOfReturningEmptyPage() {

        assertThrows(
                OrganizerProfileNotFoundException.class,
                () -> shiftService.findByOwnerId(
                        Long.MAX_VALUE, 0, 10
                )
        );
    }

    @Test
    void shouldPreserveOwnerTotalsForOutOfRangePage() {

        Long firstOwner = createOrganizer(
                "First Organizer", "environment"
        ).getId();

        Long secondOwner = createOrganizer(
                "Second Organizer", "education"
        ).getId();

        createShift("First Shift", firstOwner, "cleanup");
        createShift("Second Shift", secondOwner, "education");
        createShift("Third Shift", firstOwner, "cleanup");

        flushAndClear();

        assertShiftPage(
                shiftService.findByOwnerId(firstOwner, 5, 1),
                5, 1, 2, 2, false, true, List.of()
        );
    }

    // ==========================================
    // Invalid pagination parameters
    // ==========================================

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void shouldRejectInvalidOrganizerListingPagination(
            int page, int size) {

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.findAll(page, size)
        );
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void shouldRejectInvalidOrganizerSearchPagination(
            int page, int size) {

        assertThrows(
                InvalidRequestException.class,
                () -> organizerService.searchByTag(
                        "environment", page, size
                )
        );
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void shouldRejectInvalidShiftListingPagination(
            int page, int size) {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.findAll(page, size)
        );
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void shouldRejectInvalidShiftSearchPagination(
            int page, int size) {

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.searchByTag(
                        "cleanup", page, size
                )
        );
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void shouldRejectInvalidOwnerPagination(
            int page, int size) {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        assertThrows(
                InvalidRequestException.class,
                () -> shiftService.findByOwnerId(
                        ownerId, page, size
                )
        );
    }

    // ==========================================
    // Valid pagination boundaries
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 100})
    void shouldAcceptValidPageSizeBoundaries(int size) {

        var organizer = createOrganizer(
                "Environment Organizer", "environment"
        );

        var shift = createShift(
                "Cleanup Shift", organizer.getId(), "cleanup"
        );

        flushAndClear();

        assertOrganizerPage(
                organizerService.findAll(0, size),
                0, size, 1, 1, true, true,
                List.of(organizer.getId())
        );

        assertOrganizerPage(
                organizerService.searchByTag(
                        "environment", 0, size
                ),
                0, size, 1, 1, true, true,
                List.of(organizer.getId())
        );

        assertShiftPage(
                shiftService.findAll(0, size),
                0, size, 1, 1, true, true,
                List.of(shift.getId())
        );

        assertShiftPage(
                shiftService.searchByTag("cleanup", 0, size),
                0, size, 1, 1, true, true,
                List.of(shift.getId())
        );

        assertShiftPage(
                shiftService.findByOwnerId(
                        organizer.getId(), 0, size
                ),
                0, size, 1, 1, true, true,
                List.of(shift.getId())
        );
    }


    // ==========================================
    // Large pagination offset edge cases
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldHandleLargeOrganizerListingOffset(
            boolean hasMatches) {

        if (hasMatches) {
            createOrganizer(
                    "Environment Organizer", "environment"
            );
        }

        flushAndClear();

        assertOrganizerPage(
                organizerService.findAll(
                        Integer.MAX_VALUE, 100
                ),
                Integer.MAX_VALUE,
                100,
                hasMatches ? 1 : 0,
                hasMatches ? 1 : 0,
                !hasMatches,
                true,
                List.of()
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldHandleLargeOrganizerSearchOffset(
            boolean hasMatches) {

        createOrganizer(
                "Community Organizer",
                hasMatches ? "environment" : "education"
        );

        flushAndClear();

        assertOrganizerPage(
                organizerService.searchByTag(
                        "environment", Integer.MAX_VALUE, 100
                ),
                Integer.MAX_VALUE,
                100,
                hasMatches ? 1 : 0,
                hasMatches ? 1 : 0,
                !hasMatches,
                true,
                List.of()
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldHandleLargeShiftListingOffset(
            boolean hasMatches) {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        if (hasMatches) {
            createShift("Cleanup Shift", ownerId, "cleanup");
        }

        flushAndClear();

        assertShiftPage(
                shiftService.findAll(
                        Integer.MAX_VALUE, 100
                ),
                Integer.MAX_VALUE,
                100,
                hasMatches ? 1 : 0,
                hasMatches ? 1 : 0,
                !hasMatches,
                true,
                List.of()
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldHandleLargeShiftSearchOffset(
            boolean hasMatches) {

        Long ownerId = createOrganizer(
                "Community Organizer", "community"
        ).getId();

        createShift(
                "Volunteer Shift",
                ownerId,
                hasMatches ? "cleanup" : "education"
        );

        flushAndClear();

        assertShiftPage(
                shiftService.searchByTag(
                        "cleanup", Integer.MAX_VALUE, 100
                ),
                Integer.MAX_VALUE,
                100,
                hasMatches ? 1 : 0,
                hasMatches ? 1 : 0,
                !hasMatches,
                true,
                List.of()
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldHandleLargeOwnerPaginationOffset(
            boolean hasMatches) {

        Long ownerId = createOrganizer(
                "First Organizer", "community"
        ).getId();

        Long otherOwnerId = createOrganizer(
                "Second Organizer", "education"
        ).getId();

        createShift(
                "Volunteer Shift",
                hasMatches ? ownerId : otherOwnerId,
                "cleanup"
        );

        flushAndClear();

        assertShiftPage(
                shiftService.findByOwnerId(
                        ownerId, Integer.MAX_VALUE, 100
                ),
                Integer.MAX_VALUE,
                100,
                hasMatches ? 1 : 0,
                hasMatches ? 1 : 0,
                !hasMatches,
                true,
                List.of()
        );
    }
}
