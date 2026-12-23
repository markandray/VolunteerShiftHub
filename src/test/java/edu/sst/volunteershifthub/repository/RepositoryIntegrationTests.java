package edu.sst.volunteershifthub.repository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryIntegrationTests {

    @Autowired
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private VolunteerShiftRepository shiftRepository;

    @Autowired
    private EntityManager entityManager;

    private OrganizerProfile createOrganizer(
            String name, String email, Set<String> causes) {

        OrganizerProfile organizer = new OrganizerProfile();

        organizer.setOrganizationName(name);
        organizer.setEmail(email);
        organizer.setMission("Organizes community activities");
        organizer.setCauses(new HashSet<>(causes));

        return organizerRepository.save(organizer);
    }

    private VolunteerShift createShift(
            String title, OrganizerProfile owner, Set<String> tags) {

        VolunteerShift shift = new VolunteerShift();

        shift.setTitle(title);
        shift.setDescription("Saturday at the east entrance");
        shift.setOwner(owner);
        shift.setCauseTags(new HashSet<>(tags));

        return shiftRepository.save(shift);
    }

    @Test
    void shouldSaveAndFindOrganizer() {

        OrganizerProfile organizer = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        Long id = organizer.getId();

        entityManager.flush();
        entityManager.clear();

        assertNotNull(id);

        OrganizerProfile result = organizerRepository
                .findById(id)
                .orElseThrow();

        assertEquals("River Cleanup Collective",
                result.getOrganizationName());

        assertEquals(Set.of("environment"), result.getCauses());
    }

    @Test
    void shouldFindEmailIgnoringCase() {

        OrganizerProfile organizer = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        assertEquals(
                organizer.getId(),
                organizerRepository
                        .findByEmailIgnoreCase("RIVER-TEAM@EXAMPLE.TEST")
                        .orElseThrow()
                        .getId()
        );
    }

    @Test
    void shouldReturnEmptyForUnknownEmail() {

        assertTrue(
                organizerRepository
                        .findByEmailIgnoreCase("unknown@example.test")
                        .isEmpty()
        );
    }

    @Test
    void shouldFindDistinctOrganizersByTagIgnoringCase() {

        OrganizerProfile organizer = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment", "Environment")
        );

        var results = organizerRepository
                .findDistinctByTag("ENVIRONMENT", PageRequest.of(0, 100, Sort.by("id").ascending())).getContent();

        assertEquals(1, results.size());
        assertEquals(organizer.getId(), results.get(0).getId());
    }

    @Test
    void shouldNotMatchPartialOrganizerTag() {

        createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        assertTrue(
                organizerRepository.findDistinctByTag("env", PageRequest.of(0, 100, Sort.by("id").ascending())).isEmpty()
        );
    }

    @Test
    void shouldSaveAndFindShiftWithOwner() {

        OrganizerProfile owner = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        VolunteerShift shift = createShift(
                "Riverside sorting shift",
                owner,
                Set.of("cleanup")
        );

        Long shiftId = shift.getId();
        Long ownerId = owner.getId();

        entityManager.flush();
        entityManager.clear();

        VolunteerShift result = shiftRepository
                .findById(shiftId)
                .orElseThrow();

        assertEquals("Riverside sorting shift", result.getTitle());
        assertEquals(ownerId, result.getOwner().getId());
        assertEquals(Set.of("cleanup"), result.getCauseTags());
    }

    @Test
    void shouldFindDistinctShiftsByTagIgnoringCase() {

        OrganizerProfile owner = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        VolunteerShift shift = createShift(
                "Riverside sorting shift",
                owner,
                Set.of("cleanup", "Cleanup")
        );

        var results = shiftRepository.findDistinctByTag("CLEANUP", PageRequest.of(0, 100, Sort.by("id").ascending())).getContent();

        assertEquals(1, results.size());
        assertEquals(shift.getId(), results.get(0).getId());
    }

    @Test
    void shouldNotMatchPartialShiftTag() {

        OrganizerProfile owner = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        createShift(
                "Riverside sorting shift",
                owner,
                Set.of("cleanup")
        );

        assertTrue(
                shiftRepository.findDistinctByTag("clean", PageRequest.of(0, 100, Sort.by("id").ascending())).isEmpty()
        );
    }

    @Test
    void shouldFindShiftsByOwnerId() {

        OrganizerProfile firstOwner = createOrganizer(
                "River Cleanup Collective",
                "river-team@example.test",
                Set.of("environment")
        );

        OrganizerProfile secondOwner = createOrganizer(
                "Education Foundation",
                "education@example.test",
                Set.of("education")
        );

        VolunteerShift firstShift = createShift(
                "River sorting", firstOwner, Set.of("cleanup")
        );

        VolunteerShift secondShift = createShift(
                "Waste collection", firstOwner, Set.of("cleanup")
        );

        createShift(
                "Teaching", secondOwner, Set.of("education")
        );

        var results = shiftRepository.findByOwner_Id(firstOwner.getId(), PageRequest.of(0, 100, Sort.by("id").ascending())).getContent();

        assertEquals(2, results.size());

        assertTrue(results.stream()
                .allMatch(s -> s.getOwner().getId()
                        .equals(firstOwner.getId())));

        assertTrue(results.stream()
                .anyMatch(s -> s.getId().equals(firstShift.getId())));

        assertTrue(results.stream()
                .anyMatch(s -> s.getId().equals(secondShift.getId())));
    }

    @Test
    void shouldReturnEmptyForUnknownOwner() {

        assertTrue(
                shiftRepository.findByOwner_Id(-1L, PageRequest.of(0, 100, Sort.by("id").ascending())).isEmpty()
        );
    }
}
