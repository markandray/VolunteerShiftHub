package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.service.VolunteerShiftService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public ResponseEntity<List<VolunteerShiftResponse>> findAll() {

        return ResponseEntity.ok(
                shiftService.findAll()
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
    public ResponseEntity<List<VolunteerShiftResponse>> searchByTag(
            @RequestParam("tag") @NotBlank String tag) {

        String normalizedTag = tag.strip();

        if (normalizedTag.isEmpty() || normalizedTag.length() > 40) {
            throw new InvalidRequestException(
                    "Tag must contain between 1 and 40 characters");
        }

        return ResponseEntity.ok(
                shiftService.searchByTag(normalizedTag)
        );
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<List<VolunteerShiftResponse>> findByOwnerId(
            @PathVariable("ownerId") @Positive Long ownerId) {

        return ResponseEntity.ok(
                shiftService.findByOwnerId(ownerId)
        );
    }
}
