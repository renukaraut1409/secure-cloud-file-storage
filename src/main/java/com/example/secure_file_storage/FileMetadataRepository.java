package com.example.secure_file_storage;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {
    // This will allow us to find all files owned by a specific user
    List<FileMetadata> findByOwner(User owner);
}