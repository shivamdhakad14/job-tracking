package com.jobtracker.application;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateApplicationRequest {

    @NotBlank
    @Size(max = 200)
    private String company;

    @NotBlank
    @Size(max = 200)
    private String role;

    @Size(max = 1000)
    private String jobUrl;

    private String description;

    private UUID resumeId;

    @NotNull
    private ApplicationStatus status;

    @Size(max = 100)
    private String source;

    private OffsetDateTime appliedAt;

    @Size(max = 100)
    private String salary;

    @Size(max = 200)
    private String contact;
}
