package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class OrganizerProfileService {

    private final OrganizerProfileRepository organizerRepository;

    public OrganizerProfileService(
            OrganizerProfileRepository organizerRepository) {

        this.organizerRepository = organizerRepository;
    }

    public OrganizerProfileResponse create(
            OrganizerProfileCreateRequest request) {

        String email = normalizeEmail(request.getEmail());

        ensureEmailAvailable(email, null);

        OrganizerProfile organizer = new OrganizerProfile();

        organizer.setOrganizationName(request.getOrganizationName());
        organizer.setEmail(email);
        organizer.setMission(request.getMission());
        organizer.setCauses(new HashSet<>(request.getCauses()));

        return saveOrganizer(organizer);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {

        return organizerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {

        OrganizerProfile organizer = getOrganizerOrThrow(id);

        return toResponse(organizer);
    }

    public OrganizerProfileResponse replace(
            Long id,
            OrganizerProfileReplaceRequest request) {

        OrganizerProfile organizer = getOrganizerOrThrow(id);

        String email = normalizeEmail(request.getEmail());

        ensureEmailAvailable(email, id);

        organizer.setOrganizationName(request.getOrganizationName());
        organizer.setEmail(email);
        organizer.setMission(request.getMission());
        organizer.setCauses(new HashSet<>(request.getCauses()));

        return saveOrganizer(organizer);
    }

    public OrganizerProfileResponse patch(
            Long id,
            OrganizerProfilePatchRequest request) {

        OrganizerProfile organizer = getOrganizerOrThrow(id);

        if (request.getEmail() != null) {

            String email = normalizeEmail(request.getEmail());

            ensureEmailAvailable(email, id);

            organizer.setEmail(email);
        }

        if (request.getOrganizationName() != null) {
            organizer.setOrganizationName(
                    request.getOrganizationName()
            );
        }

        if (request.getMission() != null) {
            organizer.setMission(request.getMission());
        }

        if (request.getCauses() != null) {
            organizer.setCauses(
                    new HashSet<>(request.getCauses())
            );
        }

        return saveOrganizer(organizer);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {

        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException(
                    "Tag must not be blank"
            );
        }

        String normalizedTag = tag.strip();

        if (normalizedTag.length() > 40) {
            throw new InvalidRequestException(
                    "Tag must contain between 1 and 40 characters"
            );
        }

        return organizerRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getOrganizerOrThrow(Long id) {

        if (id == null || id <= 0) {
            throw new InvalidRequestException(
                    "Organizer ID must be positive"
            );
        }

        return organizerRepository.findById(id)
                .orElseThrow(() ->
                        new OrganizerProfileNotFoundException(
                                "Organizer profile not found: " + id
                        ));
    }

    private void ensureEmailAvailable(
            String email, Long currentId) {

        organizerRepository.findByEmailIgnoreCase(email)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(currentId)) {
                        throw new DuplicateOrganizerProfileEmailException(
                                "Organizer email already exists"
                        );
                    }
                });
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new InvalidRequestException(
                    "Organizer email is required"
            );
        }

        return email.strip().toLowerCase(Locale.ROOT);
    }

    private OrganizerProfileResponse saveOrganizer(
            OrganizerProfile organizer) {

        try {

            OrganizerProfile saved =
                    organizerRepository.saveAndFlush(organizer);

            return toResponse(saved);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateEmailViolation(exception)) {
                throw new DuplicateOrganizerProfileEmailException(
                        "Organizer email already exists",
                        exception
                );
            }

            throw exception;
        }
    }

    private boolean isDuplicateEmailViolation(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation) {

                String constraintName = violation.getConstraintName();

                if ("23505".equals(violation.getSQLState())
                        && (
                            "ukr35wjfastsdsqhvxlsbbwdfk4"
                                    .equalsIgnoreCase(constraintName)
                            || "organizer_profiles_email_key"
                                    .equalsIgnoreCase(constraintName)
                        )) {

                    return true;
                }
            }

            cause = cause.getCause();
        }

        return false;
    }

    private OrganizerProfileResponse toResponse(
            OrganizerProfile organizer) {

        return new OrganizerProfileResponse(
                organizer.getId(),
                organizer.getOrganizationName(),
                organizer.getEmail(),
                organizer.getMission(),
                organizer.getCauses()
        );
    }
}
