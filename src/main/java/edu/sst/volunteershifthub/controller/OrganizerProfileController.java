package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.service.OrganizerProfileService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/profiles")
public class OrganizerProfileController {

    private final OrganizerProfileService organizerService;

    public OrganizerProfileController(
            OrganizerProfileService organizerService) {

        this.organizerService = organizerService;
    }

    @PostMapping
    public ResponseEntity<OrganizerProfileResponse> create(
            @Valid @RequestBody OrganizerProfileCreateRequest request) {

        OrganizerProfileResponse response =
                organizerService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<OrganizerProfilePageResponse> findAll(
            @RequestParam(name = "page", defaultValue = "0")
            @Min(0) int page,

            @RequestParam(name = "size", defaultValue = "10")
            @Min(1) @Max(100) int size) {

        return ResponseEntity.ok(
                organizerService.findAll(page, size)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> findById(
            @PathVariable("id") @Positive Long id) {

        return ResponseEntity.ok(
                organizerService.findById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> replace(
            @PathVariable("id") @Positive Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request) {

        return ResponseEntity.ok(
                organizerService.replace(id, request)
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> patch(
            @PathVariable("id") @Positive Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request) {

        return ResponseEntity.ok(
                organizerService.patch(id, request)
        );
    }

    @GetMapping("/search")
    public ResponseEntity<OrganizerProfilePageResponse> searchByTag(
            @RequestParam("tag") @NotBlank String tag,

            @RequestParam(name = "page", defaultValue = "0")
            @Min(0) int page,

            @RequestParam(name = "size", defaultValue = "10")
            @Min(1) @Max(100) int size) {

        String normalizedTag = tag.strip();

        if (normalizedTag.isEmpty()
                || normalizedTag.length() > 40) {

            throw new InvalidRequestException(
                    "Tag must contain between 1 and 40 characters"
            );
        }

        return ResponseEntity.ok(
                organizerService.searchByTag(
                        normalizedTag, page, size
                )
        );
    }
}
