package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class DatabaseIntegrityIntegrationTests {

    @Autowired
    private OrganizerProfileService organizerService;

    @MockitoSpyBean
    private OrganizerProfileRepository organizerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final List<Long> createdOrganizerIds =
            new ArrayList<>();

    @BeforeEach
    void verifyTestDatabase() {

        assertEquals(
                "volunteershifthub_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                ),
                "Tests must use the isolated test database"
        );
    }

    @AfterEach
    void cleanUpTestData() {

        verifyTestDatabase();

        for (Long id : createdOrganizerIds) {
            organizerRepository.deleteById(id);
        }

        createdOrganizerIds.clear();
    }

    private String uniqueEmail() {

        return "lab03-integrity-" + UUID.randomUUID()
                + "@example.test";
    }

    private OrganizerProfileCreateRequest createRequest(
            String email) {

        OrganizerProfileCreateRequest request =
                new OrganizerProfileCreateRequest();

        request.setOrganizationName("Database Integrity Organizer");
        request.setEmail(email);
        request.setMission("Verifies database integrity and rollback");
        request.setCauses(List.of("environment", "community"));

        return request;
    }

    private boolean containsSqlState(
            Throwable exception, String expectedState) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof SQLException sqlException
                    && expectedState.equals(
                            sqlException.getSQLState())) {

                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }

    @Test
    void shouldTranslateDatabaseDuplicateEmailViolation() {

        String email = uniqueEmail();

        OrganizerProfileResponse original =
                organizerService.create(createRequest(email));

        createdOrganizerIds.add(original.getId());

        long countBefore = organizerRepository.count();

        // Simulate an availability check that missed
        // an existing email.

        doReturn(Optional.empty())
                .when(organizerRepository)
                .findByEmailIgnoreCase(email);

        DuplicateOrganizerProfileEmailException exception =
                assertThrows(
                        DuplicateOrganizerProfileEmailException.class,
                        () -> organizerService.create(
                                createRequest(email))
                );

        assertEquals(
                "Organizer email already exists",
                exception.getMessage()
        );

        assertInstanceOf(
                DataIntegrityViolationException.class,
                exception.getCause()
        );

        assertTrue(
                containsSqlState(exception, "23505"),
                "Expected a real PostgreSQL unique violation"
        );

        assertEquals(
                countBefore,
                organizerRepository.count()
        );

        assertEquals(
                1L,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM organizer_profiles
                        WHERE email = ?
                        """,
                        Long.class,
                        email
                )
        );

        OrganizerProfileResponse persisted =
                organizerService.findById(original.getId());

        assertAll(
                () -> assertEquals(
                        original.getId(), persisted.getId()),

                () -> assertEquals(
                        original.getEmail(), persisted.getEmail()),

                () -> assertEquals(
                        original.getOrganizationName(),
                        persisted.getOrganizationName()),

                () -> assertEquals(
                        original.getMission(),
                        persisted.getMission()),

                () -> assertEquals(
                        original.getCauses(),
                        persisted.getCauses())
        );
    }

    @Test
    void shouldNotTranslateUnrelatedIntegrityViolation() {

        OrganizerProfileCreateRequest request =
                createRequest(uniqueEmail());

        // Deliberately bypass controller validation.
        // The database column permits at most 255 characters.

        request.setOrganizationName("A".repeat(300));

        long countBefore = organizerRepository.count();

        DataIntegrityViolationException exception =
                assertThrows(
                        DataIntegrityViolationException.class,
                        () -> organizerService.create(request)
                );

        assertTrue(
                containsSqlState(exception, "22001"),
                "Expected a PostgreSQL string length violation"
        );

        assertEquals(
                countBefore,
                organizerRepository.count()
        );
    }

    @Test
    void shouldRollbackFlushedWritesAfterServiceException() {

        String email = uniqueEmail();

        long organizerCountBefore =
                organizerRepository.count();

        Long causeCountBefore =
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM organizer_causes",
                        Long.class
                );

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        assertThrows(
                DuplicateOrganizerProfileEmailException.class,
                () -> transaction.executeWithoutResult(status -> {

                    OrganizerProfileResponse created =
                            organizerService.create(
                                    createRequest(email));

                    assertNotNull(created.getId());

                    // saveAndFlush() has already executed SQL.
                    // The transaction has not committed yet.

                    assertEquals(
                            1L,
                            jdbcTemplate.queryForObject(
                                    """
                                    SELECT COUNT(*)
                                    FROM organizer_profiles
                                    WHERE email = ?
                                    """,
                                    Long.class,
                                    email
                            )
                    );

                    // This operation throws a runtime exception,
                    // causing the surrounding transaction to roll back.

                    organizerService.create(createRequest(email));
                })
        );

        assertEquals(
                0L,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM organizer_profiles
                        WHERE email = ?
                        """,
                        Long.class,
                        email
                )
        );

        assertEquals(
                organizerCountBefore,
                organizerRepository.count()
        );

        assertEquals(
                causeCountBefore,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM organizer_causes",
                        Long.class
                )
        );
    }
}
