package com.example.secure_file_storage;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// @Component tells Spring that this is a bean it should manage.
// OncePerRequestFilter ensures this filter runs only once for each request.
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // 1. Get the Authorization header from the incoming request.
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String username;

        // 2. Check if the header is missing or doesn't start with "Bearer ".
        // If so, we pass the request to the next filter in the chain and stop.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Extract the JWT from the "Bearer " prefix.
        jwt = authHeader.substring(7);

        // 4. Extract the username from the JWT using our JwtService.
        username = jwtService.extractUsername(jwt);

        // 5. Check if we have a username AND the user is not already authenticated.
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // Load the user's details from the database using the UserDetailsService.
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);

            // 6. Validate the token against the user details.
            if (jwtService.isTokenValid(jwt, userDetails.getUsername())) {
                // If the token is valid, create an authentication token.
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null, // We don't need credentials
                        userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // 7. Update the Spring Security Context with the new authentication token.
                // This marks the user as authenticated for this request.
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        // 8. Pass the request to the next filter in the chain.
        filterChain.doFilter(request, response);
    }
}