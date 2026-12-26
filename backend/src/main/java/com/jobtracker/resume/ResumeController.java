package com.jobtracker.resume;

import com.jobtracker.common.dto.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jobtracker.resume.ResumeService.ResumeResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ResumeResponse>>> getAllResumeByUserId(@RequestParam UUID userId){
        List<ResumeResponse> allResume = resumeService.getAllResume(userId);
        return ResponseEntity.ok(ApiResponse.success(allResume));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ResumeResponse>> uploadResume(@RequestParam UUID userId,
                                                                          @RequestParam @NotBlank @Size(max = 100) String label,
                                                                          @RequestParam MultipartFile multipartFile) {
        try {
            ResumeResponse upload = resumeService.upload(userId, label, multipartFile);
            return ResponseEntity.ok(ApiResponse.success(upload));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<ApiResponse<String>> download(@PathVariable UUID id, @RequestParam UUID userId) {
        String url = resumeService.downloadUrl(userId, id);
        return ResponseEntity.ok(ApiResponse.success(url));
    }

}
