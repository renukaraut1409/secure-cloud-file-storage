package com.example.secure_file_storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import java.io.IOException;

@Service
public class S3Service {
    public byte[] downloadFile(String key) throws IOException {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
        return s3Client.getObject(getObjectRequest).readAllBytes();
    }

    private final S3Client s3Client;

    // Read the bucket name from application.properties
    @Value("${app.aws.s3.bucket-name}")
    private String bucketName;

    // Spring automatically provides the S3Client bean
    public S3Service(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    /**
     * Uploads a file to the S3 bucket.
     *
     * @param key      The unique key (filename) for the object in S3.
     * @param fileData The file content as a byte array.
     */
    public void uploadFile(String key, byte[] fileData) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(fileData));
    }
}