package com.jobtracker.application;

import com.jobtracker.common.exception.BusinessRuleViolationException;
import com.jobtracker.common.exception.ResourceNotFoundException;
import com.jobtracker.resume.Resume;
import com.jobtracker.resume.ResumeRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public ApplicationResponse createApplication(
            CreateApplicationRequest request, UUID userId) {

        Resume resume = getResume(request.getResumeId(), userId);

        Application application = Application.builder()
                .userId(userId)
                .company(request.getCompany().trim())
                .role(request.getRole().trim())
                .jobUrl(request.getJobUrl())
                .description(request.getDescription())
                .resume(resume)
                .status(request.getStatus() != null
                        ? request.getStatus()
                        : ApplicationStatus.SAVED)
                .source(request.getSource())
                .appliedAt(request.getAppliedAt())
                .salary(request.getSalary())
                .contact(request.getContact())
                .build();

        Application saved = applicationRepository.save(application);

        log.info(
                "Application created successfully. applicationId={}, userId={}",
                saved.getId(),
                userId
        );

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(UUID applicationId, UUID userId) {

        Application application = findApplication(applicationId, userId);
        return mapToResponse(application);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplications(
            ApplicationStatus status,
            String company,
            Pageable pageable, UUID userId) {

        String searchCompany = StringUtils.hasText(company)
                ? company.trim()
                : null;

        return applicationRepository.searchApplications(
                userId,
                status,
                searchCompany,
                pageable
        ).map(this::mapToResponse);
    }

    @Transactional
    public ApplicationResponse updateApplication(
            UUID applicationId,
            UpdateApplicationRequest request, UUID userId) {

        Application application = findApplication(applicationId, userId);

        Resume resume = getResume(request.getResumeId(), userId);

        application.setCompany(request.getCompany().trim());
        application.setRole(request.getRole().trim());
        application.setJobUrl(request.getJobUrl());
        application.setDescription(request.getDescription());
        application.setResume(resume);
        application.setStatus(request.getStatus());
        application.setSource(request.getSource());
        application.setAppliedAt(request.getAppliedAt());
        application.setSalary(request.getSalary());
        application.setContact(request.getContact());

        Application updated = applicationRepository.save(application);

        log.info(
                "Application updated successfully. applicationId={}, userId={}",
                applicationId,
                userId
        );

        return mapToResponse(updated);
    }

    @Transactional
    public void deleteApplication(UUID applicationId, UUID userId) {

        Application application = findApplication(applicationId, userId);

        applicationRepository.delete(application);

        log.info(
                "Application deleted successfully. applicationId={}, userId={}",
                applicationId,
                userId
        );
    }
    public long countApplications(UUID userId) {
        return applicationRepository.countByUserId(userId);
    }

    public long countApplicationsByStatus(ApplicationStatus status, UUID userId) {

        return applicationRepository.countByUserIdAndStatus(
                userId,
                status
        );
    }

    private Application findApplication(
            UUID applicationId,
            UUID userId) {

        return applicationRepository
                .findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found with id: " + applicationId
                ));
    }

    private Resume getResume(UUID resumeId, UUID userId)  {

        if (resumeId == null) {
            return null;
        }

        return resumeRepository
                .findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "Resume not found or does not belong to the current user",
                        HttpStatus.BAD_REQUEST.toString()
                ));
    }

    private ApplicationResponse mapToResponse(Application application) {

        Resume resume = application.getResume();

        return ApplicationResponse.builder()
                .id(application.getId())
                .userId(application.getUserId())
                .company(application.getCompany())
                .role(application.getRole())
                .jobUrl(application.getJobUrl())
                .description(application.getDescription())
                .resumeId(resume != null ? resume.getId() : null)
                .resumeLabel(resume != null ? resume.getLabel() : null)
                .status(application.getStatus())
                .source(application.getSource())
                .appliedAt(application.getAppliedAt())
                .salary(application.getSalary())
                .contact(application.getContact())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .build();
    }
}
