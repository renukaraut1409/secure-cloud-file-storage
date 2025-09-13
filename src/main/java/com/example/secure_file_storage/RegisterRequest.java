package com.example.secure_file_storage;

import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
}