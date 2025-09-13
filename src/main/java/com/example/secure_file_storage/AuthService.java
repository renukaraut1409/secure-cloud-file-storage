package com.example.secure_file_storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // --- NEW FIELDS ---
    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired
    private JwtService jwtService;

    // --- EXISTING METHOD ---
    public User registerUser(RegisterRequest registerRequest) {
        if (userRepository.findByUsername(registerRequest.getUsername()).isPresent()) {
            throw new RuntimeException("Error: Username is already taken!");
        }
        User newUser = new User();
        newUser.setUsername(registerRequest.getUsername());
        newUser.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        newUser.setRole("ROLE_USER");
        return userRepository.save(newUser);
    }

    // --- NEW METHOD ---
    public String loginUser(LoginRequest loginRequest) {
        // This line uses Spring Security's manager to validate the username and
        // password.
        // If the details are wrong, it will throw an exception and the method will
        // stop.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        // If authentication was successful, we can proceed.
        if (authentication.isAuthenticated()) {
            // Generate a JWT for the authenticated user and return it.
            return jwtService.generateToken(loginRequest.getUsername());
        } else {
            // This case should not be reached if authentication fails, as it throws an
            // exception.
            throw new UsernameNotFoundException("Invalid user request!");
        }
    }
}