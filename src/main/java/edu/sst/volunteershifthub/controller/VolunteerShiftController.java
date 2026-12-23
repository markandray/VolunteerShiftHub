package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/listings")
public class VolunteerShiftController {

    private final VolunteerShiftService shiftService;

    public VolunteerShiftController(
            VolunteerShiftService shiftService) {

        this.shiftService = shiftService;
    }

    @PostMapping
    public ResponseEntity<VolunteerShiftResponse> create(
            @Valid @RequestBody VolunteerShiftCreateRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(shiftService.create(request));
    }

    @GetMapping
    public ResponseEntity<VolunteerShiftPageResponse> findAll(
            @RequestParam(name = "page", defaultValue = "0")
            @Min(0) int page,

            @RequestParam(name = "size", defaultValue = "10")
            @Min(1) @Max(100) int size) {

        return ResponseEntity.ok(
                shiftService.findAll(page, size)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> findById(
            @PathVariable("id") @Positive Long id) {

        return ResponseEntity.ok(
                shiftService.findById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> replace(
            @PathVariable("id") @Positive Long id,
            @Valid @RequestBody VolunteerShiftReplaceRequest request) {

        return ResponseEntity.ok(
                shiftService.replace(id, request)
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> patch(
            @PathVariable("id") @Positive Long id,
            @Valid @RequestBody VolunteerShiftPatchRequest request) {

        return ResponseEntity.ok(
                shiftService.patch(id, request)
        );
    }

    @GetMapping("/search")
    public ResponseEntity<VolunteerShiftPageResponse> searchByTag(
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
                shiftService.searchByTag(
                        normalizedTag, page, size
                )
        );
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<VolunteerShiftPageResponse> findByOwnerId(
            @PathVariable("ownerId") @Positive Long ownerId,

            @RequestParam(name = "page", defaultValue = "0")
            @Min(0) int page,

            @RequestParam(name = "size", defaultValue = "10")
            @Min(1) @Max(100) int size) {

        return ResponseEntity.ok(
                shiftService.findByOwnerId(
                        ownerId, page, size
                )
        );
    }
}
