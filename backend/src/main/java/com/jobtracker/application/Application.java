package com.jobtracker.application;

import com.jobtracker.resume.Resume;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "applications",
        indexes = {
                @Index(
                        name = "idx_applications_user_id",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_applications_user_status",
                        columnList = "user_id, status"
                ),
                @Index(
                        name = "idx_applications_user_applied_at",
                        columnList = "user_id, applied_at"
                ),
                @Index(
                        name = "idx_applications_company",
                        columnList = "user_id, company"
                ),
                @Index(
                        name = "idx_applications_resume_id",
                        columnList = "resume_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String company;

    @Column(nullable = false, length = 200)
    private String role;

    @Column(name = "job_url", length = 1000)
    private String jobUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "resume_id",
            foreignKey = @ForeignKey(name = "fk_applications_resume")
    )
    private Resume resume;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ApplicationStatus status = ApplicationStatus.SAVED;

    @Column(length = 100)
    private String source;

    @Column(name = "applied_at")
    private OffsetDateTime appliedAt;

    @Column(length = 100)
    private String salary;

    @Column(length = 200)
    private String contact;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
