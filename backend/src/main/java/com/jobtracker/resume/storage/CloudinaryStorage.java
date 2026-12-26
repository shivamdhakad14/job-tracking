
package com.jobtracker.resume.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.jobtracker.common.dto.CloudinaryProperties;
import com.jobtracker.common.exception.BusinessRuleViolationException;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Component
@RequiredArgsConstructor
public class CloudinaryStorage {

    private final Cloudinary cloudinary;
    private final CloudinaryProperties cloudinaryProperties;

    public void upload(UUID userId, String publicId, byte[] content) {
        try {
            Map<String, Object> options = new HashMap<>();
            options.put("folder", buildFolder(userId));
            options.put("public_id", publicId);
            options.put("overwrite", false);
            options.put("resource_type", "raw");
            options.put("type", "authenticated");

            cloudinary.uploader().upload(content, options);

            log.info("Resume uploaded successfully for userId={}", userId);

        } catch (IOException | RuntimeException e) {
            log.error("Resume upload failed for userId={}", userId, e);

            throw new BusinessRuleViolationException(
                    "File storage is unavailable",
                    HttpStatus.BAD_GATEWAY.toString()
            );
        }
    }

    public String downloadUrl(String publicId) {
        try {
            return cloudinary.privateDownload(
                    publicId,
                    "",
                    ObjectUtils.asMap(
                            "resource_type", "raw",
                            "type", "authenticated",
                            "attachment", true,
                            "expires_at",
                            Instant.now().plus(Duration.ofMinutes(5)).getEpochSecond()
                    )
            );
        } catch (Exception e) {
            log.error("Could not generate resume download URL", e);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not create download link",
                    e
            );
        }
    }

    public void delete(String publicId) {
        try {
            cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "raw",
                            "type", "authenticated",
                            "invalidate", true
                    )
            );
        } catch (IOException | RuntimeException e) {
            log.warn("Orphaned Cloudinary file: {}", publicId, e);
        }
    }

    private String buildFolder(UUID userId) {
        return "%s/%s".formatted(
                cloudinaryProperties.folderPrefix(),
                userId
        );
    }
}
