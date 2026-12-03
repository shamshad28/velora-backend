package com.velora.file;

import java.time.Instant;
import org.springframework.core.io.Resource;

public final class FileDtos {

    private FileDtos() {}

    public record FileResponse(String id, String name, String contentType, long sizeBytes, String uploadedBy, Instant createdAt) {
        public static FileResponse from(FileRecord f) {
            return new FileResponse(f.getId(), f.getName(), f.getContentType(), f.getSizeBytes(), f.getUploadedBy(), f.getCreatedAt());
        }
    }

    public record DownloadedFile(String name, String contentType, Resource resource) {}
}
