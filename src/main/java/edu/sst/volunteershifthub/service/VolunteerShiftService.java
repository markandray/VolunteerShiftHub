package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository organizerRepository;

    public VolunteerShiftService(
            VolunteerShiftRepository shiftRepository,
            OrganizerProfileRepository organizerRepository) {

        this.shiftRepository = shiftRepository;
        this.organizerRepository = organizerRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(
            VolunteerShiftCreateRequest request) {

        OrganizerProfile owner =
                getOwnerOrThrow(request.getOwnerId());

        VolunteerShift shift = new VolunteerShift();

        shift.setTitle(request.getTitle().strip());
        shift.setDescription(request.getDescription().strip());
        shift.setCauseTags(normalizeTags(request.getCauseTags()));
        shift.setOwner(owner);

        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> findAll() {

        return shiftRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public VolunteerShiftResponse findById(Long id) {

        return toResponse(getShiftOrThrow(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(
            Long id,
            VolunteerShiftReplaceRequest request) {

        VolunteerShift shift = getShiftOrThrow(id);

        OrganizerProfile owner =
                getOwnerOrThrow(request.getOwnerId());

        shift.setTitle(request.getTitle().strip());
        shift.setDescription(request.getDescription().strip());
        shift.setCauseTags(normalizeTags(request.getCauseTags()));
        shift.setOwner(owner);

        return toResponse(shiftRepository.save(shift));
    }

    @Transactional
    public VolunteerShiftResponse patch(
            Long id,
            VolunteerShiftPatchRequest request) {

        VolunteerShift shift = getShiftOrThrow(id);

        if (request.getOwnerId() != null) {
            shift.setOwner(
                    getOwnerOrThrow(request.getOwnerId())
            );
        }

        if (request.getTitle() != null) {
            shift.setTitle(request.getTitle().strip());
        }

        if (request.getDescription() != null) {
            shift.setDescription(
                    request.getDescription().strip()
            );
        }

        if (request.getCauseTags() != null) {
            shift.setCauseTags(
                    normalizeTags(request.getCauseTags())
            );
        }

        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> searchByTag(String tag) {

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

        return shiftRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {

        getOwnerOrThrow(ownerId);

        return shiftRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private VolunteerShift getShiftOrThrow(Long id) {

        if (id == null || id <= 0) {
            throw new InvalidRequestException(
                    "Volunteer shift ID must be positive"
            );
        }

        return shiftRepository.findById(id)
                .orElseThrow(() ->
                        new VolunteerShiftNotFoundException(
                                "Volunteer shift not found with ID: " + id
                        ));
    }

    private OrganizerProfile getOwnerOrThrow(Long ownerId) {

        if (ownerId == null) {
            throw new InvalidRequestException(
                    "Owner ID is required"
            );
        }

        if (ownerId <= 0) {
            throw new InvalidRequestException(
                    "Owner ID must be positive"
            );
        }

        return organizerRepository.findById(ownerId)
                .orElseThrow(() ->
                        new OrganizerProfileNotFoundException(
                                "Organizer not found with ID: " + ownerId
                        ));
    }

    private Set<String> normalizeTags(List<String> tags) {

        Set<String> normalizedTags = new HashSet<>();

        for (String tag : tags) {
            normalizedTags.add(
                    tag.strip().toLowerCase(Locale.ROOT)
            );
        }

        return normalizedTags;
    }

    private VolunteerShiftResponse toResponse(
            VolunteerShift shift) {

        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                shift.getCauseTags(),
                shift.getOwner().getId()
        );
    }
}
