package com.jobtracker.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Page<Application> findAllByUserId(
            UUID userId,
            Pageable pageable
    );
    @EntityGraph(attributePaths = "resume")
    Optional<Application> findByIdAndUserId(UUID id, UUID userId);
    List<Application> findAllByUserIdAndStatus(
            UUID userId,
            ApplicationStatus status
    );
    List<Application> findAllByUserIdAndCompanyContainingIgnoreCase(
            UUID userId,
            String company
    );
    List<Application> findAllByUserIdOrderByAppliedAtDesc(UUID userId);
    List<Application> findAllByUserIdAndStatusOrderByAppliedAtDesc(
            UUID userId,
            ApplicationStatus status
    );
    List<Application> findTop5ByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Application> findAllByUserIdAndCompanyContainingIgnoreCaseAndStatus(
            UUID userId,
            String company,
            ApplicationStatus status
    );

    @EntityGraph(attributePaths = "resume")
    @Query("""
    SELECT a
    FROM Application a
    WHERE a.userId = :userId
      AND (
          CAST(:status AS string) IS NULL
          OR a.status = :status
      )
      AND (
          CAST(:company AS string) IS NULL
          OR LOWER(a.company) LIKE LOWER(
              CONCAT('%', CAST(:company AS string), '%')
          )
      )
    ORDER BY a.createdAt DESC
    """)
    Page<Application> searchApplications(
            @Param("userId") UUID userId,
            @Param("status") ApplicationStatus status,
            @Param("company") String company,
            Pageable pageable
    );

    long countByUserIdAndStatus(
            UUID userId,
            ApplicationStatus status
    );
    long countByUserId(UUID userId);
    boolean existsByIdAndUserId(UUID id, UUID userId);
    void deleteByIdAndUserId(UUID id, UUID userId);
}
