package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public ResponseEntity<List<OrganizerProfileResponse>> findAll() {

        return ResponseEntity.ok(
                organizerService.findAll()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> findById(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(
                organizerService.findById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> replace(
            @PathVariable("id") Long id,
            @Valid @RequestBody OrganizerProfileReplaceRequest request) {

        return ResponseEntity.ok(
                organizerService.replace(id, request)
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrganizerProfileResponse> patch(
            @PathVariable("id") Long id,
            @Valid @RequestBody OrganizerProfilePatchRequest request) {

        return ResponseEntity.ok(
                organizerService.patch(id, request)
        );
    }

    @GetMapping("/search")
    public ResponseEntity<List<OrganizerProfileResponse>> searchByTag(
            @RequestParam("tag") String tag) {

        return ResponseEntity.ok(
                organizerService.searchByTag(tag)
        );
    }
}
