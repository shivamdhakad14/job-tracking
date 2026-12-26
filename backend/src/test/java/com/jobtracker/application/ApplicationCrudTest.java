package com.jobtracker.application;

import com.jobtracker.common.exception.BusinessRuleViolationException;
import com.jobtracker.common.exception.ResourceNotFoundException;
import com.jobtracker.resume.Resume;
import com.jobtracker.resume.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationCrudTest {
    private final UUID userId = UUID.randomUUID();
    private final UUID applicationId = UUID.randomUUID();
    private final UUID resumeId = UUID.randomUUID();

    @Mock private ApplicationRepository applications;
    @Mock private ResumeRepository resumes;
    @InjectMocks private ApplicationService service;

    private Application existing() {
        return Application.builder().id(applicationId).userId(userId)
                .company("Example").role("Engineer").status(ApplicationStatus.APPLIED).build();
    }

    @Test
    void createTrimsNamesAndDefaultsStatus() {
        var request = CreateApplicationRequest.builder().company(" Example ").role(" Engineer ").build();
        when(applications.save(any(Application.class))).thenAnswer(call -> call.getArgument(0));

        var response = service.createApplication(request, userId);

        var captor = ArgumentCaptor.forClass(Application.class);
        verify(applications).save(captor.capture());
        assertEquals(userId, captor.getValue().getUserId());
        assertEquals("Example", response.getCompany());
        assertEquals("Engineer", response.getRole());
        assertEquals(ApplicationStatus.SAVED, response.getStatus());
        assertNull(response.getResumeId());
        verifyNoInteractions(resumes);
    }

    @Test
    void createCopiesFieldsAndLinksResume() {
        var resume = Resume.builder().id(resumeId).label("Java").build();
        var date = OffsetDateTime.parse("2026-12-26T10:00:00+05:30");
        var request = CreateApplicationRequest.builder().company("Example").role("Engineer")
                .resumeId(resumeId).status(ApplicationStatus.INTERVIEW).appliedAt(date)
                .jobUrl("https://example.com/jobs/1").description("Backend")
                .source("Referral").salary("100k").contact("Recruiter").build();
        when(resumes.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(applications.save(any(Application.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.createApplication(request, userId);

        assertEquals(resumeId, result.getResumeId());
        assertEquals("Java", result.getResumeLabel());
        assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());
        assertEquals(date, result.getAppliedAt());
        assertEquals("Referral", result.getSource());
        assertEquals("100k", result.getSalary());
        assertEquals("Recruiter", result.getContact());
        assertEquals("Backend", result.getDescription());
        assertEquals("https://example.com/jobs/1", result.getJobUrl());
    }

    @Test
    void createRejectsUnavailableResume() {
        var request = CreateApplicationRequest.builder().company("Example").role("Engineer")
                .resumeId(resumeId).build();
        when(resumes.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.empty());

        assertThrows(BusinessRuleViolationException.class, () -> service.createApplication(request, userId));
        verify(applications, never()).save(any());
    }

    @Test
    void getMissingApplicationThrows() {
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getApplication(applicationId, userId));
    }

    @Test
    void listTrimsCompanyAndPreservesPageMetadata() {
        var page = PageRequest.of(1, 2);
        when(applications.searchApplications(userId, ApplicationStatus.APPLIED, "Example", page))
                .thenReturn(new PageImpl<>(List.of(existing()), page, 3));

        var result = service.getApplications(ApplicationStatus.APPLIED, " Example ", page, userId);

        assertEquals(3, result.getTotalElements());
        assertEquals(1, result.getNumber());
        assertEquals(applicationId, result.getContent().getFirst().getId());
    }

    @Test
    void listTreatsBlankCompanyAsNoFilter() {
        var page = PageRequest.of(0, 10);
        when(applications.searchApplications(userId, null, null, page))
                .thenReturn(new PageImpl<>(List.of(), page, 0));
        assertTrue(service.getApplications(null, "  ", page, userId).isEmpty());
    }

    @Test
    void updateChangesFieldsAndCanRemoveResume() {
        var application = existing();
        application.setResume(Resume.builder().id(resumeId).label("Java").build());
        var request = UpdateApplicationRequest.builder().company(" Updated ").role(" Lead ")
                .status(ApplicationStatus.OFFER).salary("120k").build();
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.of(application));
        when(applications.save(application)).thenReturn(application);

        var result = service.updateApplication(applicationId, request, userId);

        assertEquals("Updated", result.getCompany());
        assertEquals("Lead", result.getRole());
        assertEquals(ApplicationStatus.OFFER, result.getStatus());
        assertEquals("120k", result.getSalary());
        assertNull(result.getResumeId());
        verifyNoInteractions(resumes);
    }

    @Test
    void updateMissingApplicationDoesNotSave() {
        var request = UpdateApplicationRequest.builder().company("Example").role("Engineer")
                .status(ApplicationStatus.APPLIED).build();
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateApplication(applicationId, request, userId));
        verify(applications, never()).save(any());
    }

    @Test
    void updateRejectsUnavailableResumeBeforeSaving() {
        var request = UpdateApplicationRequest.builder().company("Example").role("Engineer")
                .status(ApplicationStatus.APPLIED).resumeId(resumeId).build();
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.of(existing()));
        when(resumes.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.empty());
        assertThrows(BusinessRuleViolationException.class, () -> service.updateApplication(applicationId, request, userId));
        verify(applications, never()).save(any());
    }

    @Test
    void deleteRemovesExistingApplication() {
        var application = existing();
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.of(application));
        service.deleteApplication(applicationId, userId);
        verify(applications).delete(application);
    }

    @Test
    void deleteMissingApplicationDoesNotDelete() {
        when(applications.findByIdAndUserId(applicationId, userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteApplication(applicationId, userId));
        verify(applications, never()).delete(any());
    }

    @Test
    void countsReturnRepositoryValuesIncludingZero() {
        when(applications.countByUserId(userId)).thenReturn(12L);
        when(applications.countByUserIdAndStatus(userId, ApplicationStatus.INTERVIEW)).thenReturn(0L);
        assertEquals(12, service.countApplications(userId));
        assertEquals(0, service.countApplicationsByStatus(ApplicationStatus.INTERVIEW, userId));
    }
}
