package com.example.secure_file_storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    @Autowired
    private FileService fileService;

    // --- EXISTING ENDPOINT ---
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file, Principal principal) {
        String username = principal.getName();
        try {
            fileService.uploadFile(file, username);
            return ResponseEntity.ok("File uploaded successfully: " + file.getOriginalFilename());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error uploading file: " + e.getMessage());
        }
    }

    // --- NEW ENDPOINT: LIST USER'S FILES ---
    @GetMapping("/my-files")
    public ResponseEntity<List<FileMetadataDTO>> getMyFiles(Principal principal) {
        String username = principal.getName();
        List<FileMetadataDTO> files = fileService.getFilesForUser(username);
        return ResponseEntity.ok(files);
    }

    // --- NEW ENDPOINT: DOWNLOAD A FILE ---
    @GetMapping("/{fileId}/download")
    public ResponseEntity<ByteArrayResource> downloadFile(@PathVariable Long fileId, Principal principal) {
        try {
            String username = principal.getName();
            byte[] data = fileService.downloadFile(fileId, username);
            FileMetadata metadata = fileService.getFileMetadata(fileId); // We'll add this helper method next

            ByteArrayResource resource = new ByteArrayResource(data);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + metadata.getOriginalFilename())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(data.length)
                    .body(resource);
        } catch (Exception e) {
            // To keep it simple, we'll return a 403 Forbidden for any error (e.g., file not
            // found, access denied)
            return ResponseEntity.status(403).body(null);
        }
    }

    // --- NEW ENDPOINT: DOWNLOAD ALL FILES AS ZIP ---
    @GetMapping("/download-all")
    public ResponseEntity<ByteArrayResource> downloadAllFilesAsZip(Principal principal) {
        try {
            String username = principal.getName();
            byte[] data = fileService.downloadAllFilesAsZip(username);

            ByteArrayResource resource = new ByteArrayResource(data);

            // Create a unique filename for the zip, e.g., "files-20250913.zip"
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String zipFilename = "files-" + timestamp + ".zip";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + zipFilename)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM) // A generic type for binary data
                    .contentLength(data.length)
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.status(500).body(null);
        }
    }

}