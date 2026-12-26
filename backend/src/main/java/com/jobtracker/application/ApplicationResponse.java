package com.jobtracker.application;

import jakarta.persistence.criteria.CriteriaBuilder;
import lombok.*;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {

    private UUID id;

    private UUID userId;

    private String company;

    private String role;

    private String jobUrl;

    private String description;

    private UUID resumeId;

    private String resumeLabel;

    private ApplicationStatus status;

    private String source;

    private OffsetDateTime appliedAt;

    private String salary;

    private String contact;

    private Instant createdAt;

    private Instant updatedAt;
}
