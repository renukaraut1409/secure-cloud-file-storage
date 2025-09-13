package com.example.secure_file_storage;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor // A Lombok annotation to create a constructor with all fields
public class LoginResponse {
    private String token;
}