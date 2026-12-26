package com.jobtracker.resume;

import com.jobtracker.auth.User;
import com.jobtracker.auth.UserRepository;
import com.jobtracker.common.exception.ResourceNotFoundException;
import com.jobtracker.resume.storage.CloudinaryStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.preauth.RequestAttributeAuthenticationFilter;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yaml.snakeyaml.events.Event;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.apache.commons.codec.digest.DigestUtils.sha256;

@Service
@RequiredArgsConstructor
public class ResumeService {

    public record ResumeResponse(UUID id, String label, String fileName, Instant createdAt) {}

    private final CloudinaryStorage cloudinaryStorage;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;

    public ResumeResponse upload(UUID userId, String label, MultipartFile file) throws IOException {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user not found"));

        byte[] content = file.getBytes();
        String extension = detectType(content);
        String hash = sha256(content);
        Optional<Resume> existing = findByHash(user.getId(), hash);

        if (existing.isPresent()){
            Resume resume = existing.get();
            return new ResumeResponse(resume.getId(), resume.getLabel(),
                    resume.getFilePath(), resume.getCreatedAt());
        }

        String publicId = "jobtracker/resumes/" + user.getId() + "/" + UUID.randomUUID() + extension;
        cloudinaryStorage.upload(user.getId(), publicId, content);

        Resume resume = Resume.builder()
                .label(label)
                .sha256(hash)
                .userId(user.getId())
                .filePath(publicId)
                .build();

        Resume save = resumeRepository.save(resume);
        return new ResumeResponse(save.getId(), save.getLabel(),
                save.getFilePath(), save.getCreatedAt());
    }

    public List<ResumeResponse> getAllResume(UUID userId){
        List<Resume> resumes = resumeRepository.findAllByUserId(userId);
        return resumes.stream()
                .map(resume -> {
                    return new ResumeResponse(resume.getId(), resume.getLabel(), resume.getFilePath(), resume.getCreatedAt());
                }).toList();
    }

    public String downloadUrl(UUID userId, UUID id) {
        return cloudinaryStorage.downloadUrl(path(userId, id));
    }

    void delete(UUID userId, UUID id) {
        String path = path(userId, id);
        try {
           resumeRepository.deleteByIdAndUserId(id, userId);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resume is used by an application");
        }
        cloudinaryStorage.delete(path);
    }

    private String path(UUID userId, UUID id) {
        Resume resume = resumeRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("resume not found"));
        return resume.getFilePath();
    }

    private Optional<Resume> findByHash(UUID userId, String hash) {
        return resumeRepository.findByUserIdAndSha256(userId, hash);
    }

    private static String detectType(byte[] content) throws IOException {
        if (content.length > 4 && new String(content, 0, 4).equals("%PDF")) return ".pdf";
        try (var zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.getName().equals("word/document.xml")) return ".docx";
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF and DOCX files are allowed");
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

}
