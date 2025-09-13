package com.example.secure_file_storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class FileService {
    public byte[] downloadAllFilesAsZip(String username) throws Exception {
        // 1. Get the list of all file metadata for the logged-in user.
        List<FileMetadataDTO> userFiles = getFilesForUser(username);

        // 2. Create an in-memory byte stream to hold the ZIP data.
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {

            // 3. Loop through each file that the user owns.
            for (FileMetadataDTO fileDto : userFiles) {
                // 4. For each file, download and decrypt its content.
                byte[] decryptedContent = downloadFile(fileDto.getId(), username);

                // 5. Create a new entry in the ZIP file with the original filename.
                ZipEntry zipEntry = new ZipEntry(fileDto.getOriginalFilename());
                zos.putNextEntry(zipEntry);

                // 6. Write the decrypted file content into the ZIP entry.
                zos.write(decryptedContent);

                // 7. Close the current entry to prepare for the next one.
                zos.closeEntry();
            }
        } // The try-with-resources block will automatically close the ZipOutputStream.

        // 8. Return the complete ZIP file as a byte array.
        return baos.toByteArray();
    }

    public FileMetadata getFileMetadata(Long fileId) {
        return fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + fileId));
    }

    public byte[] downloadFile(Long fileId, String username) throws Exception {
        // 1. Find the file's metadata in our database.
        FileMetadata metadata = fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + fileId));

        // 2. IMPORTANT SECURITY CHECK: Verify the user requesting the file is the
        // owner.
        if (!metadata.getOwner().getUsername().equals(username)) {
            throw new AccessDeniedException("User does not have permission to access this file");
        }

        // 3. Download the encrypted file from S3.
        byte[] encryptedData = s3Service.downloadFile(metadata.getS3ObjectKey());

        // The data in S3 is a Base64 string, so we convert it back to bytes for
        // decryption.
        String encryptedContentBase64 = new String(encryptedData);

        // 4. Decrypt the data using our EncryptionService.
        return encryptionService.decrypt(encryptedContentBase64);
    }

    public List<FileMetadataDTO> getFilesForUser(String username) {
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        return fileMetadataRepository.findByOwner(owner).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private FileMetadataDTO convertToDto(FileMetadata metadata) {
        FileMetadataDTO dto = new FileMetadataDTO();
        dto.setId(metadata.getId());
        dto.setOriginalFilename(metadata.getOriginalFilename());
        dto.setFileSize(metadata.getFileSize());
        dto.setUploadTimestamp(metadata.getUploadTimestamp());
        return dto;
    }

    @Autowired
    private S3Service s3Service;

    @Autowired
    private EncryptionService encryptionService;

    @Autowired
    private FileMetadataRepository fileMetadataRepository;

    @Autowired
    private UserRepository userRepository;

    public void uploadFile(MultipartFile file, String username) throws Exception {
        // 1. Find the user who is uploading the file.
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        // 2. Generate a unique key for the file to be stored in S3.
        // This prevents filename collisions.
        String s3ObjectKey = UUID.randomUUID().toString() + "-" + file.getOriginalFilename();

        // 3. Get the file's content as bytes.
        byte[] fileBytes = file.getBytes();

        // 4. Encrypt the file's content using our EncryptionService.
        String encryptedContentBase64 = encryptionService.encrypt(fileBytes);
        byte[] encryptedBytes = encryptedContentBase64.getBytes(); // Store the Base64 string as bytes

        // 5. Upload the *encrypted* file bytes to S3 using our S3Service.
        s3Service.uploadFile(s3ObjectKey, encryptedBytes);

        // 6. Create and save the file's metadata to our own database.
        FileMetadata metadata = new FileMetadata();
        metadata.setOriginalFilename(file.getOriginalFilename());
        metadata.setS3ObjectKey(s3ObjectKey);
        metadata.setFileSize(file.getSize());
        metadata.setOwner(owner);
        metadata.setUploadTimestamp(LocalDateTime.now());

        fileMetadataRepository.save(metadata);
    }
}