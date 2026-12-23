package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

    public VolunteerShiftPageResponse findAll(
            int page, int size) {

        Pageable pageable = createPageable(page, size);

        return toPageResponse(
                PaginationSupport.fetchPage(
                        pageable,
                        shiftRepository::findAll
                )
        );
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

    public VolunteerShiftPageResponse searchByTag(
            String tag, int page, int size) {

        Pageable pageable = createPageable(page, size);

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

        return toPageResponse(
                PaginationSupport.fetchPage(
                        pageable,
                        p -> shiftRepository.findDistinctByTag(
                                normalizedTag, p
                        )
                )
        );
    }

    public VolunteerShiftPageResponse findByOwnerId(
            Long ownerId, int page, int size) {

        Pageable pageable = createPageable(page, size);

        getOwnerOrThrow(ownerId);

        return toPageResponse(
                PaginationSupport.fetchPage(
                        pageable,
                        p -> shiftRepository.findByOwner_Id(
                                ownerId, p
                        )
                )
        );
    }

    private Pageable createPageable(int page, int size) {

        if (page < 0) {
            throw new InvalidRequestException(
                    "Page must be greater than or equal to 0"
            );
        }

        if (size < 1 || size > 100) {
            throw new InvalidRequestException(
                    "Size must be between 1 and 100"
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by("id").ascending()
        );
    }

    private VolunteerShiftPageResponse toPageResponse(
            Page<VolunteerShift> result) {

        Page<VolunteerShiftResponse> mapped =
                result.map(this::toResponse);

        boolean noMatches = mapped.getTotalElements() == 0;

        return new VolunteerShiftPageResponse(
                mapped.getContent(),
                mapped.getNumber(),
                mapped.getSize(),
                mapped.getTotalElements(),
                mapped.getTotalPages(),
                noMatches || mapped.isFirst(),
                noMatches || (long) mapped.getNumber() + 1 >= mapped.getTotalPages()
        );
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
