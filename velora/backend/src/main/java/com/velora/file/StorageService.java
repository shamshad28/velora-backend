package com.velora.file;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Where file bytes live. Today: local disk. For production add S3Storage / R2Storage
 * implementing this same interface; nothing else in the app has to change.
 */
public interface StorageService {

    /** Saves the file and returns an opaque key to store in the database. */
    String store(String tenantId, String projectId, MultipartFile file);

    Resource load(String key);

    void delete(String key);
}
