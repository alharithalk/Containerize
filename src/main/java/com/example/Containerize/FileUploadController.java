package com.example.Containerize;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class FileUploadController {

    // Directory INSIDE the container where uploaded files are stored.
    // Bind-mounted to a Windows folder via docker-compose.
    private static final String UPLOAD_DIR = "uploaded_files";

    private final UploadMetadataRepository uploadMetadataRepository;

    // Constructor injection - Spring automatically provides the repository bean
    public FileUploadController(UploadMetadataRepository uploadMetadataRepository) {
        this.uploadMetadataRepository = uploadMetadataRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "File is empty"));
        }

        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            Path destination = uploadPath.resolve(file.getOriginalFilename());
            file.transferTo(destination);

            // ---- Save metadata to the database ----
            UploadMetadata metadata = new UploadMetadata(
                    file.getOriginalFilename(),
                    destination.toAbsolutePath().toString(),
                    file.getSize(),
                    file.getContentType(),
                    LocalDateTime.now()
            );
            uploadMetadataRepository.save(metadata);

            return ResponseEntity.ok(Map.of(
                    "message", "File uploaded successfully",
                    "filename", file.getOriginalFilename(),
                    "savedPath", destination.toAbsolutePath().toString(),
                    "metadataId", String.valueOf(metadata.getId())
            ));

        } catch (IOException e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to store file: " + e.getMessage()));
        }
    }
}