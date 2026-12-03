package com.velora.file;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.file.FileDtos.DownloadedFile;
import com.velora.file.FileDtos.FileResponse;
import com.velora.project.Project;
import com.velora.project.ProjectAccess;
import com.velora.project.ProjectNotifier;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "webp", "gif",
            "txt", "csv", "md", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "zip", "fig", "xd", "psd", "ai");

    private final FileRepository files;
    private final StorageService storage;
    private final ProjectAccess access;
    private final ProjectNotifier notifier;

    @Transactional
    public FileResponse upload(String projectId, MultipartFile file) {
        Project project = access.require(projectId);
        if (file.isEmpty()) {
            throw ApiException.badRequest("File is empty");
        }
        String safeName = cleanName(file.getOriginalFilename());
        validateAllowedExtension(safeName);
        AuthUser me = CurrentUser.get();

        FileRecord r = new FileRecord();
        r.setTenantId(me.tenantId());
        r.setProjectId(projectId);
        r.setUploadedBy(me.userId());
        r.setName(safeName);
        r.setContentType(cleanContentType(file.getContentType()));
        r.setSizeBytes(file.getSize());
        r.setStorageKey(storage.store(me.tenantId(), projectId, file));
        FileRecord saved = files.save(r);
        notifier.notifyProjectMembers(project, "New file uploaded", "A new file was uploaded: " + safeName);
        return FileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<FileResponse> list(String projectId) {
        access.require(projectId);
        return files.findAllByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, CurrentUser.tenantId())
                .stream().map(FileResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(String projectId, String fileId) {
        access.require(projectId);
        FileRecord r = find(projectId, fileId);
        return new DownloadedFile(r.getName(), r.getContentType(), storage.load(r.getStorageKey()));
    }

    /** Admin can delete any file in their tenant; a client only their own uploads. */
    @Transactional
    public void delete(String projectId, String fileId) {
        access.require(projectId);
        FileRecord r = find(projectId, fileId);
        if (!CurrentUser.isAdmin() && !r.getUploadedBy().equals(CurrentUser.get().userId())) {
            throw ApiException.forbidden("You can only delete your own files");
        }
        files.delete(r);
        storage.delete(r.getStorageKey());
    }

    private FileRecord find(String projectId, String fileId) {
        return files.findByIdAndProjectIdAndTenantId(fileId, projectId, CurrentUser.tenantId())
                .orElseThrow(() -> ApiException.notFound("File"));
    }

    private static void validateAllowedExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        String ext = dot >= 0 && dot < filename.length() - 1
                ? filename.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("File type not allowed. Allowed: " + String.join(", ", ALLOWED_EXTENSIONS));
        }
    }

    private static String cleanName(String original) {
        String n = original == null ? "" : original.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (n.isEmpty()) {
            return "file";
        }
        return n.length() > 255 ? n.substring(0, 255) : n;
    }

    private static String cleanContentType(String type) {
        if (type == null) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        try {
            MediaType.parseMediaType(type);
            return type;
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }
}
