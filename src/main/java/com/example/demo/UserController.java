package com.example.demo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;
@org.springframework.context.annotation.Profile("legacy")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        Optional<User> user =
                userRepository.findByEmail(jwt.getSubject());

        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized"));
        }

        return ResponseEntity.ok(profile(user.get()));
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, String> request) {

        Optional<User> result =
                userRepository.findByEmail(jwt.getSubject());

        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized"));
        }

        String name = request.get("displayName");

        if (name == null || name.isBlank() || name.length() > 80) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid display name"));
        }

        User user = result.get();
        user.setDisplayName(name.trim());

        return ResponseEntity.ok(
                profile(userRepository.save(user)));
    }

    private Map<String, Object> profile(User user) {
        return Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "displayName", user.getDisplayName() == null
                        ? "" : user.getDisplayName()
        );
    }
}