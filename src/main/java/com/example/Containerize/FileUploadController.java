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
import java.util.Map;

@RestController
public class FileUploadController {

    // Directory INSIDE the container where uploaded files are stored.
    // This path is what we will bind-mount to a Windows folder via docker-compose.
    private static final String UPLOAD_DIR = "uploaded_files";

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "File is empty"));
        }

        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);

            // Create the directory if it doesn't already exist
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            Path destination = uploadPath.resolve(file.getOriginalFilename());
            file.transferTo(destination);

            return ResponseEntity.ok(Map.of(
                    "message", "File uploaded successfully",
                    "filename", file.getOriginalFilename(),
                    "savedPath", destination.toAbsolutePath().toString()
            ));

        } catch (IOException e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to store file: " + e.getMessage()));
        }
    }
}