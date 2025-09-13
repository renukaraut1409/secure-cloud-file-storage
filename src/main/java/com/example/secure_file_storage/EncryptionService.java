package com.example.secure_file_storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class EncryptionService {

    @Value("${file.encryption.key}")
    private String secretKey;

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";

    // Encrypts the file data
    public String encrypt(byte[] data) throws Exception {
        // Generate a random Initialization Vector (IV)
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivParameterSpec = new IvParameterSpec(iv);

        SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey.getBytes(), ALGORITHM);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec);

        // Encrypt the actual data
        byte[] encryptedData = cipher.doFinal(data);

        // Combine IV and encrypted data. The IV is needed for decryption.
        byte[] combined = new byte[iv.length + encryptedData.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedData, 0, combined, iv.length, encryptedData.length);

        // Return the combined data as a Base64 encoded string
        return Base64.getEncoder().encodeToString(combined);
    }

    // Decrypts the file data
    public byte[] decrypt(String encryptedString) throws Exception {
        // Decode the Base64 string to get the combined IV and data
        byte[] combined = Base64.getDecoder().decode(encryptedString);

        // Extract the IV (first 16 bytes)
        byte[] iv = new byte[16];
        System.arraycopy(combined, 0, iv, 0, iv.length);
        IvParameterSpec ivParameterSpec = new IvParameterSpec(iv);

        // Extract the actual encrypted data
        byte[] encryptedData = new byte[combined.length - 16];
        System.arraycopy(combined, 16, encryptedData, 0, encryptedData.length);

        SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey.getBytes(), ALGORITHM);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec);

        // Decrypt the data and return it
        return cipher.doFinal(encryptedData);
    }
}