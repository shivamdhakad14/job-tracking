package com.jobtracker.application;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@Validated
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> createApplication(
            @Valid @RequestBody CreateApplicationRequest request, @RequestParam UUID userId) {

        ApplicationResponse response =
                applicationService.createApplication(request, userId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponse> getApplication(
            @PathVariable UUID id, @RequestParam UUID userId) {

        return ResponseEntity.ok(
                applicationService.getApplication(id, userId)
        );
    }

    @GetMapping
    public ResponseEntity<Page<ApplicationResponse>> getApplications(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String company,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            @RequestParam UUID userId) {

        if (!sortBy.matches("createdAt|updatedAt|appliedAt|company|role")) {
            throw new IllegalArgumentException("Invalid sort field");
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy)
        );

        return ResponseEntity.ok(
                applicationService.getApplications(
                        status,
                        company,
                        pageable,
                        userId
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApplicationResponse> updateApplication(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateApplicationRequest request, @RequestParam UUID userId) {

        return ResponseEntity.ok(
                applicationService.updateApplication(id, request, userId)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApplication(
            @PathVariable UUID id, @RequestParam UUID userId) {

        applicationService.deleteApplication(id, userId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats/count")
    public ResponseEntity<Long> countApplications(@RequestParam UUID userId) {

        return ResponseEntity.ok(
                applicationService.countApplications(userId)
        );
    }

    @GetMapping("/stats/count/{status}")
    public ResponseEntity<Long> countApplicationsByStatus(
            @PathVariable ApplicationStatus status, @RequestParam UUID userId) {

        return ResponseEntity.ok(
                applicationService.countApplicationsByStatus(status, userId)
        );
    }
}
