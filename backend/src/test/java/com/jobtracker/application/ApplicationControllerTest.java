package com.jobtracker.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ApplicationControllerTest {
    @Mock private ApplicationService service;
    private ApplicationController controller;
    private MockMvc mvc;
    private final UUID userId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private static final String BASE = "/api/v1/applications";

    @BeforeEach
    void setUp() {
        controller = new ApplicationController(service);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void createReturnsCreated() throws Exception {
        when(service.createApplication(any(CreateApplicationRequest.class), eq(userId)))
                .thenReturn(ApplicationResponse.builder().id(id).company("Example").build());
        mvc.perform(post(BASE).param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"company\":\"Example\",\"role\":\"Engineer\"}"))
                .andExpect(status().isCreated());
        verify(service).createApplication(any(CreateApplicationRequest.class), eq(userId));
    }

    @Test
    void createRejectsBlankCompanyAndRole() throws Exception {
        mvc.perform(post(BASE).param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"company\":\" \",\"role\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void createRequiresUserId() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"company\":\"Example\",\"role\":\"Engineer\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void getReturnsApplication() throws Exception {
        when(service.getApplication(id, userId))
                .thenReturn(ApplicationResponse.builder().id(id).company("Example").build());
        mvc.perform(get(BASE + "/{id}", id).param("userId", userId.toString()))
                .andExpect(status().isOk());
        verify(service).getApplication(id, userId);
    }

    @Test
    void malformedIdIsRejected() throws Exception {
        mvc.perform(get(BASE + "/{id}", "not-a-uuid").param("userId", userId.toString()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void listPassesFiltersAndPagination() throws Exception {
        when(service.getApplications(eq(ApplicationStatus.INTERVIEW), eq("Example"), any(), eq(userId)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 0));
        mvc.perform(get(BASE).param("userId", userId.toString())
                .param("status", "INTERVIEW").param("company", "Example")
                .param("page", "1").param("size", "5").param("sortBy", "role").param("direction", "ASC"))
                .andExpect(status().isOk());
        verify(service).getApplications(eq(ApplicationStatus.INTERVIEW), eq("Example"),
                argThat(p -> p.getPageNumber() == 1 && p.getPageSize() == 5
                        && p.getSort().getOrderFor("role") != null), eq(userId));
    }

    @Test
    void invalidStatusIsRejected() throws Exception {
        mvc.perform(get(BASE).param("userId", userId.toString()).param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void invalidSortAndNegativePageAreRejectedByController() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.getApplications(null, null, 0, 10, "unknown", org.springframework.data.domain.Sort.Direction.ASC, userId));
        assertThrows(IllegalArgumentException.class,
                () -> controller.getApplications(null, null, -1, 10, "createdAt", org.springframework.data.domain.Sort.Direction.ASC, userId));
        assertThrows(IllegalArgumentException.class,
                () -> controller.getApplications(null, null, 0, 0, "createdAt", org.springframework.data.domain.Sort.Direction.ASC, userId));
        verifyNoInteractions(service);
    }

    @Test
    void updateReturnsOk() throws Exception {
        when(service.updateApplication(eq(id), any(UpdateApplicationRequest.class), eq(userId)))
                .thenReturn(ApplicationResponse.builder().id(id).status(ApplicationStatus.OFFER).build());
        mvc.perform(put(BASE + "/{id}", id).param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"company\":\"Example\",\"role\":\"Engineer\",\"status\":\"OFFER\"}"))
                .andExpect(status().isOk());
        verify(service).updateApplication(eq(id), any(UpdateApplicationRequest.class), eq(userId));
    }

    @Test
    void updateRequiresStatus() throws Exception {
        mvc.perform(put(BASE + "/{id}", id).param("userId", userId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"company\":\"Example\",\"role\":\"Engineer\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete(BASE + "/{id}", id).param("userId", userId.toString()))
                .andExpect(status().isNoContent());
        verify(service).deleteApplication(id, userId);
    }

    @Test
    void countEndpointsReturnValues() throws Exception {
        when(service.countApplications(userId)).thenReturn(4L);
        when(service.countApplicationsByStatus(ApplicationStatus.OFFER, userId)).thenReturn(0L);
        mvc.perform(get(BASE + "/stats/count").param("userId", userId.toString()))
                .andExpect(status().isOk()).andExpect(content().string("4"));
        mvc.perform(get(BASE + "/stats/count/OFFER").param("userId", userId.toString()))
                .andExpect(status().isOk()).andExpect(content().string("0"));
    }
}
