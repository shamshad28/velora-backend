package com.velora.file;

import com.velora.file.FileDtos.DownloadedFile;
import com.velora.file.FileDtos.FileResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/projects/{projectId}/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileResponse upload(@PathVariable String projectId, @RequestParam("file") MultipartFile file) {
        return service.upload(projectId, file);
    }

    @GetMapping
    public List<FileResponse> list(@PathVariable String projectId) {
        return service.list(projectId);
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> download(@PathVariable String projectId, @PathVariable String fileId) {
        DownloadedFile f = service.download(projectId, fileId);
        return ResponseEntity.ok()
                // "attachment" forces a download instead of rendering uploaded HTML/SVG in the browser
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(f.name(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(f.contentType()))
                .body(f.resource());
    }

    @DeleteMapping("/{fileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String projectId, @PathVariable String fileId) {
        service.delete(projectId, fileId);
    }
}
