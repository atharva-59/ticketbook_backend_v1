package com.bookmyshow.user_service.service;

import com.bookmyshow.user_service.dto.UserDTO;
import com.bookmyshow.user_service.entity.User;
import com.bookmyshow.user_service.repository.UserRepository;
import com.bookmyshow.user_service.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService; // Injected from ApplicationConfig

    /**
     * Registers a new user and returns a JWT token.
     */
    public UserDTO.AuthResponse register(UserDTO.RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("Email already registered");
        }
        if (userRepository.existsByPhone(req.getPhone())) {
            throw new RuntimeException("Phone already registered");
        }

        User user = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .phone(req.getPhone())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(User.Role.USER)
                .build();

        user = userRepository.save(user);

        // Load details via the injected service to generate the token
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        return new UserDTO.AuthResponse(token, toResponse(user));
    }

    /**
     * Authenticates a user and returns a JWT token.
     */
    public UserDTO.AuthResponse login(UserDTO.LoginRequest req) {
        // This triggers the authentication flow (checking password against DB)
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));

        // If we reach here, authentication was successful
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found after authentication"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        return new UserDTO.AuthResponse(token, toResponse(user));
    }

    /**
     * Fetches a single user by ID.
     */
    public UserDTO.UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
        return toResponse(user);
    }

    /**
     * Fetches all registered users.
     */
    public List<UserDTO.UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Helper method to map Entity to DTO.
     */
    private UserDTO.UserResponse toResponse(User user) {
        UserDTO.UserResponse r = new UserDTO.UserResponse();
        r.setId(user.getId());
        r.setName(user.getName());
        r.setEmail(user.getEmail());
        r.setPhone(user.getPhone());
        r.setRole(user.getRole().name());
        return r;
    }
}