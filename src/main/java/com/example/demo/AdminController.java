package com.example.demo;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
@org.springframework.context.annotation.Profile("legacy")
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;

    public AdminController(
            GameRepository gameRepository,
            UserRepository userRepository,
            SubscriptionRepository subscriptionRepository) {

        this.gameRepository = gameRepository;
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @PostMapping("/games")
    public ResponseEntity<?> addGame(@RequestBody Game game) {

        if (!validGame(game)) {
            return ResponseEntity.badRequest()
                    .body("Title and genre are required");
        }

        return ResponseEntity.status(201)
                .body(gameRepository.save(game));
    }

    @PutMapping("/games/{id}")
    public ResponseEntity<?> updateGame(
            @PathVariable Long id,
            @RequestBody Game updatedGame) {

        if (!validGame(updatedGame)) {
            return ResponseEntity.badRequest()
                    .body("Title and genre are required");
        }

        return gameRepository.findById(id)
                .<ResponseEntity<?>>map(game -> {

                    game.setTitle(updatedGame.getTitle());
                    game.setGenre(updatedGame.getGenre());
                    game.setDescription(updatedGame.getDescription());
                    game.setPlatform(updatedGame.getPlatform());
                    game.setDeveloper(updatedGame.getDeveloper());
                    game.setImageUrl(updatedGame.getImageUrl());

                    return ResponseEntity.ok(
                            gameRepository.save(game));

                })
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @DeleteMapping("/games/{id}")
    public ResponseEntity<?> deleteGame(@PathVariable Long id) {

        if (!gameRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        gameRepository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public List<Map<String, Object>> getUsers() {

        return userRepository.findAll().stream()
                .map(user -> Map.<String, Object>of(
                        "id", user.getId(),
                        "email", user.getEmail(),
                        "displayName", user.getDisplayName() == null
                                ? "" : user.getDisplayName(),
                        "role", user.getRole() == null
                                ? "USER" : user.getRole()
                ))
                .toList();
    }

    @GetMapping("/subscriptions")
    public List<Subscription> getSubscriptions() {

        return subscriptionRepository.findAll();
    }

    @PutMapping("/subscriptions/{id}/cancel")
    public ResponseEntity<?> cancelSubscription(
            @PathVariable Long id) {

        return subscriptionRepository.findById(id)
                .<ResponseEntity<?>>map(subscription -> {

                    subscription.setStatus("CANCELLED");

                    return ResponseEntity.ok(
                            subscriptionRepository.save(subscription));

                })
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    private boolean validGame(Game game) {

        return game.getId() == null
                && game.getTitle() != null
                && !game.getTitle().isBlank()
                && game.getGenre() != null
                && !game.getGenre().isBlank();
    }
}