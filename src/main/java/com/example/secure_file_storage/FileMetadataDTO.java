package com.example.secure_file_storage;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FileMetadataDTO {
    private Long id;
    private String originalFilename;
    private Long fileSize;
    private LocalDateTime uploadTimestamp;
}