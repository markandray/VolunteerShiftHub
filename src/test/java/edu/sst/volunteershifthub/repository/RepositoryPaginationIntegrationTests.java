package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryPaginationIntegrationTests {

    @Autowired
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private VolunteerShiftRepository shiftRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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

    private Pageable pageable(int page, int size) {

        return PageRequest.of(
                page,
                size,
                Sort.by("id").ascending()
        );
    }

    private OrganizerProfile createOrganizer(
            String name,
            Set<String> causes) {

        OrganizerProfile organizer = new OrganizerProfile();

        organizer.setOrganizationName(name);
        organizer.setEmail(
                "pagination-" + UUID.randomUUID() + "@example.test"
        );
        organizer.setMission(
                "Organizes community volunteer activities"
        );
        organizer.setCauses(new HashSet<>(causes));

        return organizerRepository.save(organizer);
    }

    private VolunteerShift createShift(
            String title,
            OrganizerProfile owner,
            Set<String> tags) {

        VolunteerShift shift = new VolunteerShift();

        shift.setTitle(title);
        shift.setDescription("Saturday at the community center");
        shift.setOwner(owner);
        shift.setCauseTags(new HashSet<>(tags));

        return shiftRepository.save(shift);
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }

    private List<Long> organizerIds(
            Page<OrganizerProfile> page) {

        return page.getContent()
                .stream()
                .map(OrganizerProfile::getId)
                .toList();
    }

    private List<Long> shiftIds(
            Page<VolunteerShift> page) {

        return page.getContent()
                .stream()
                .map(VolunteerShift::getId)
                .toList();
    }

    private void assertMetadata(
            Page<?> result,
            int page,
            int size,
            long totalElements,
            int totalPages,
            int contentSize,
            boolean first,
            boolean last) {

        assertAll(
                () -> assertEquals(page, result.getNumber()),
                () -> assertEquals(size, result.getSize()),
                () -> assertEquals(
                        totalElements,
                        result.getTotalElements()
                ),
                () -> assertEquals(
                        totalPages,
                        result.getTotalPages()
                ),
                () -> assertEquals(
                        contentSize,
                        result.getNumberOfElements()
                ),
                () -> assertEquals(first, result.isFirst()),
                () -> assertEquals(last, result.isLast())
        );
    }

    // ==========================================
    // Organizer findAll pagination
    // ==========================================

    @Test
    void shouldPaginateAllOrganizersInAscendingIdOrder() {

        OrganizerProfile first = createOrganizer(
                "Organizer One", Set.of("environment")
        );

        OrganizerProfile second = createOrganizer(
                "Organizer Two", Set.of("education")
        );

        OrganizerProfile third = createOrganizer(
                "Organizer Three", Set.of("community")
        );

        OrganizerProfile fourth = createOrganizer(
                "Organizer Four", Set.of("health")
        );

        OrganizerProfile fifth = createOrganizer(
                "Organizer Five", Set.of("environment")
        );

        flushAndClear();

        var firstPage = organizerRepository.findAll(pageable(0, 2));
        var middlePage = organizerRepository.findAll(pageable(1, 2));
        var lastPage = organizerRepository.findAll(pageable(2, 2));

        assertEquals(
                List.of(first.getId(), second.getId()),
                organizerIds(firstPage)
        );

        assertEquals(
                List.of(third.getId(), fourth.getId()),
                organizerIds(middlePage)
        );

        assertEquals(
                List.of(fifth.getId()),
                organizerIds(lastPage)
        );

        assertMetadata(firstPage, 0, 2, 5, 3, 2, true, false);
        assertMetadata(middlePage, 1, 2, 5, 3, 2, false, false);
        assertMetadata(lastPage, 2, 2, 5, 3, 1, false, true);
    }

    @Test
    void shouldReturnEmptyOrganizerPageWhenDatabaseIsEmpty() {

        var result = organizerRepository.findAll(pageable(0, 10));

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 10, 0, 0, 0, true, true);
    }

    @Test
    void shouldPreserveOrganizerTotalsForOutOfRangePage() {

        createOrganizer("Organizer One", Set.of("environment"));
        createOrganizer("Organizer Two", Set.of("education"));
        createOrganizer("Organizer Three", Set.of("community"));

        flushAndClear();

        var result = organizerRepository.findAll(pageable(5, 2));

        assertTrue(result.isEmpty());

        assertMetadata(result, 5, 2, 3, 2, 0, false, true);
    }

    // ==========================================
    // Volunteer shift findAll pagination
    // ==========================================

    @Test
    void shouldPaginateAllShiftsInAscendingIdOrder() {

        OrganizerProfile owner = createOrganizer(
                "Community Organizer", Set.of("community")
        );

        VolunteerShift first = createShift(
                "First Shift", owner, Set.of("cleanup")
        );

        VolunteerShift second = createShift(
                "Second Shift", owner, Set.of("education")
        );

        VolunteerShift third = createShift(
                "Third Shift", owner, Set.of("cleanup")
        );

        VolunteerShift fourth = createShift(
                "Fourth Shift", owner, Set.of("health")
        );

        VolunteerShift fifth = createShift(
                "Fifth Shift", owner, Set.of("community")
        );

        flushAndClear();

        var firstPage = shiftRepository.findAll(pageable(0, 2));
        var middlePage = shiftRepository.findAll(pageable(1, 2));
        var lastPage = shiftRepository.findAll(pageable(2, 2));

        assertEquals(
                List.of(first.getId(), second.getId()),
                shiftIds(firstPage)
        );

        assertEquals(
                List.of(third.getId(), fourth.getId()),
                shiftIds(middlePage)
        );

        assertEquals(
                List.of(fifth.getId()),
                shiftIds(lastPage)
        );

        assertMetadata(firstPage, 0, 2, 5, 3, 2, true, false);
        assertMetadata(middlePage, 1, 2, 5, 3, 2, false, false);
        assertMetadata(lastPage, 2, 2, 5, 3, 1, false, true);
    }

    @Test
    void shouldReturnEmptyShiftPageWhenDatabaseIsEmpty() {

        var result = shiftRepository.findAll(pageable(0, 10));

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 10, 0, 0, 0, true, true);
    }

    @Test
    void shouldPreserveShiftTotalsForOutOfRangePage() {

        OrganizerProfile owner = createOrganizer(
                "Community Organizer", Set.of("community")
        );

        createShift("First Shift", owner, Set.of("cleanup"));
        createShift("Second Shift", owner, Set.of("education"));
        createShift("Third Shift", owner, Set.of("community"));

        flushAndClear();

        var result = shiftRepository.findAll(pageable(5, 2));

        assertTrue(result.isEmpty());

        assertMetadata(result, 5, 2, 3, 2, 0, false, true);
    }

    // ==========================================
    // Organizer tag search pagination
    // ==========================================

    @Test
    void shouldFilterAndCountDistinctOrganizersBeforePagination() {

        OrganizerProfile first = createOrganizer(
                "Organizer One",
                Set.of("environment", "Environment")
        );

        createOrganizer(
                "Organizer Two", Set.of("education")
        );

        OrganizerProfile third = createOrganizer(
                "Organizer Three", Set.of("ENVIRONMENT")
        );

        createOrganizer(
                "Organizer Four", Set.of("health")
        );

        OrganizerProfile fifth = createOrganizer(
                "Organizer Five", Set.of("environment")
        );

        flushAndClear();

        var firstPage = organizerRepository.findDistinctByTag(
                "ENVIRONMENT", pageable(0, 2)
        );

        var secondPage = organizerRepository.findDistinctByTag(
                "environment", pageable(1, 2)
        );

        assertEquals(
                List.of(first.getId(), third.getId()),
                organizerIds(firstPage)
        );

        assertEquals(
                List.of(fifth.getId()),
                organizerIds(secondPage)
        );

        assertMetadata(firstPage, 0, 2, 3, 2, 2, true, false);
        assertMetadata(secondPage, 1, 2, 3, 2, 1, false, true);
    }

    @Test
    void shouldReturnEmptyOrganizerSearchForNoMatchingTag() {

        createOrganizer(
                "Environment Organizer", Set.of("environment")
        );

        flushAndClear();

        var result = organizerRepository.findDistinctByTag(
                "education", pageable(0, 2)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 2, 0, 0, 0, true, true);
    }

    @Test
    void shouldPreserveFilteredOrganizerTotalsForOutOfRangePage() {

        createOrganizer(
                "Organizer One",
                Set.of("environment", "Environment")
        );

        createOrganizer(
                "Organizer Two", Set.of("education")
        );

        createOrganizer(
                "Organizer Three", Set.of("environment")
        );

        flushAndClear();

        var result = organizerRepository.findDistinctByTag(
                "environment", pageable(4, 1)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 4, 1, 2, 2, 0, false, true);
    }

    // ==========================================
    // Volunteer shift tag search pagination
    // ==========================================

    @Test
    void shouldFilterAndCountDistinctShiftsBeforePagination() {

        OrganizerProfile owner = createOrganizer(
                "Community Organizer", Set.of("community")
        );

        VolunteerShift first = createShift(
                "First Shift",
                owner,
                Set.of("cleanup", "Cleanup")
        );

        createShift(
                "Second Shift", owner, Set.of("education")
        );

        VolunteerShift third = createShift(
                "Third Shift", owner, Set.of("CLEANUP")
        );

        createShift(
                "Fourth Shift", owner, Set.of("health")
        );

        VolunteerShift fifth = createShift(
                "Fifth Shift", owner, Set.of("cleanup")
        );

        flushAndClear();

        var firstPage = shiftRepository.findDistinctByTag(
                "CLEANUP", pageable(0, 2)
        );

        var secondPage = shiftRepository.findDistinctByTag(
                "cleanup", pageable(1, 2)
        );

        assertEquals(
                List.of(first.getId(), third.getId()),
                shiftIds(firstPage)
        );

        assertEquals(
                List.of(fifth.getId()),
                shiftIds(secondPage)
        );

        assertMetadata(firstPage, 0, 2, 3, 2, 2, true, false);
        assertMetadata(secondPage, 1, 2, 3, 2, 1, false, true);
    }

    @Test
    void shouldReturnEmptyShiftSearchForNoMatchingTag() {

        OrganizerProfile owner = createOrganizer(
                "Community Organizer", Set.of("community")
        );

        createShift("Cleanup Shift", owner, Set.of("cleanup"));

        flushAndClear();

        var result = shiftRepository.findDistinctByTag(
                "education", pageable(0, 2)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 2, 0, 0, 0, true, true);
    }

    @Test
    void shouldPreserveFilteredShiftTotalsForOutOfRangePage() {

        OrganizerProfile owner = createOrganizer(
                "Community Organizer", Set.of("community")
        );

        createShift(
                "First Shift",
                owner,
                Set.of("cleanup", "Cleanup")
        );

        createShift("Second Shift", owner, Set.of("education"));
        createShift("Third Shift", owner, Set.of("cleanup"));

        flushAndClear();

        var result = shiftRepository.findDistinctByTag(
                "cleanup", pageable(4, 1)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 4, 1, 2, 2, 0, false, true);
    }

    // ==========================================
    // Owner-specific pagination
    // ==========================================

    @Test
    void shouldFilterShiftsByOwnerBeforePagination() {

        OrganizerProfile firstOwner = createOrganizer(
                "First Organizer", Set.of("environment")
        );

        OrganizerProfile secondOwner = createOrganizer(
                "Second Organizer", Set.of("education")
        );

        VolunteerShift first = createShift(
                "First Shift", firstOwner, Set.of("cleanup")
        );

        createShift(
                "Second Shift", secondOwner, Set.of("education")
        );

        VolunteerShift third = createShift(
                "Third Shift", firstOwner, Set.of("cleanup")
        );

        createShift(
                "Fourth Shift", secondOwner, Set.of("education")
        );

        VolunteerShift fifth = createShift(
                "Fifth Shift", firstOwner, Set.of("cleanup")
        );

        flushAndClear();

        var firstPage = shiftRepository.findByOwner_Id(
                firstOwner.getId(), pageable(0, 2)
        );

        var secondPage = shiftRepository.findByOwner_Id(
                firstOwner.getId(), pageable(1, 2)
        );

        assertEquals(
                List.of(first.getId(), third.getId()),
                shiftIds(firstPage)
        );

        assertEquals(
                List.of(fifth.getId()),
                shiftIds(secondPage)
        );

        assertTrue(
                firstPage.getContent().stream()
                        .allMatch(shift -> shift.getOwner()
                                .getId().equals(firstOwner.getId()))
        );

        assertMetadata(firstPage, 0, 2, 3, 2, 2, true, false);
        assertMetadata(secondPage, 1, 2, 3, 2, 1, false, true);
    }

    @Test
    void shouldReturnEmptyPageForExistingOwnerWithoutShifts() {

        OrganizerProfile firstOwner = createOrganizer(
                "First Organizer", Set.of("environment")
        );

        OrganizerProfile secondOwner = createOrganizer(
                "Second Organizer", Set.of("education")
        );

        createShift(
                "Education Shift", secondOwner, Set.of("education")
        );

        flushAndClear();

        var result = shiftRepository.findByOwner_Id(
                firstOwner.getId(), pageable(0, 10)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 10, 0, 0, 0, true, true);
    }

    @Test
    void shouldReturnEmptyRepositoryPageForUnknownOwner() {

        var result = shiftRepository.findByOwner_Id(
                Long.MAX_VALUE, pageable(0, 10)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 0, 10, 0, 0, 0, true, true);
    }

    @Test
    void shouldPreserveOwnerTotalsForOutOfRangePage() {

        OrganizerProfile firstOwner = createOrganizer(
                "First Organizer", Set.of("environment")
        );

        OrganizerProfile secondOwner = createOrganizer(
                "Second Organizer", Set.of("education")
        );

        createShift("First Shift", firstOwner, Set.of("cleanup"));
        createShift("Second Shift", secondOwner, Set.of("education"));
        createShift("Third Shift", firstOwner, Set.of("cleanup"));

        flushAndClear();

        var result = shiftRepository.findByOwner_Id(
                firstOwner.getId(), pageable(5, 1)
        );

        assertTrue(result.isEmpty());

        assertMetadata(result, 5, 1, 2, 2, 0, false, true);
    }
}
