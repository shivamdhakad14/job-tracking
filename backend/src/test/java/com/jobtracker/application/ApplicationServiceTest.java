package com.jobtracker.application;

import com.jobtracker.resume.Resume;
import com.jobtracker.resume.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ResumeRepository resumeRepository;

    @InjectMocks
    private ApplicationService service;

    @Test
    void getApplicationIncludesLinkedResumeDetails() {
        UUID userId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();

        Resume resume = Resume.builder().id(resumeId).label("Backend resume").build();
        Application application = Application.builder()
                .id(applicationId)
                .userId(userId)
                .company("Example Co")
                .role("Backend Engineer")
                .resume(resume)
                .build();

        when(applicationRepository.findByIdAndUserId(applicationId, userId))
                .thenReturn(Optional.of(application));

        ApplicationResponse response = service.getApplication(applicationId, userId);

        assertEquals(resumeId, response.getResumeId());
        assertEquals("Backend resume", response.getResumeLabel());
    }

    @Test
    void listApplicationsHandlesMissingResume() {
        UUID userId = UUID.randomUUID();
        var pageable = PageRequest.of(0, 10);
        Application application = Application.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .company("Example Co")
                .role("Engineer")
                .build();

        when(applicationRepository.searchApplications(userId, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(application), pageable, 1));

        var result = service.getApplications(null, null, pageable, userId);

        assertEquals(1, result.getTotalElements());
        assertNull(result.getContent().getFirst().getResumeId());
        assertNull(result.getContent().getFirst().getResumeLabel());
    }

    @Test
    void applicationReadQueriesFetchResume() throws Exception {
        var byId = ApplicationRepository.class.getMethod("findByIdAndUserId", UUID.class, UUID.class);
        var search = ApplicationRepository.class.getMethod(
                "searchApplications", UUID.class, ApplicationStatus.class, String.class,
                org.springframework.data.domain.Pageable.class);

        assertArrayEquals(new String[]{"resume"}, byId.getAnnotation(EntityGraph.class).attributePaths());
        assertArrayEquals(new String[]{"resume"}, search.getAnnotation(EntityGraph.class).attributePaths());
    }
}
