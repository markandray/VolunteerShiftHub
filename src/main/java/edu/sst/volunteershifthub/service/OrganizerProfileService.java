package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

        try {
            OrganizerProfile saved =
                    organizerRepository.saveAndFlush(organizer);

            return toResponse(saved);

        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Organizer data conflicts with a database constraint",
                    exception
            );
        }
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

        try {
            return toResponse(
                    organizerRepository.saveAndFlush(organizer)
            );

        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Organizer data conflicts with a database constraint",
                    exception
            );
        }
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

        try {
            return toResponse(
                    organizerRepository.saveAndFlush(organizer)
            );

        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Organizer data conflicts with a database constraint",
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {

        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tag must not be blank"
            );
        }

        return organizerRepository.findDistinctByTag(tag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getOrganizerOrThrow(Long id) {

        return organizerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(
            String email, Long currentId) {

        organizerRepository.findByEmailIgnoreCase(email)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(currentId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Organizer email already exists"
                        );
                    }
                });
    }

    private String normalizeEmail(String email) {

        return email.toLowerCase(Locale.ROOT);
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
