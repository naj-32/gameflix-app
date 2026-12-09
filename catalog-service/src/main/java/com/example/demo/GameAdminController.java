package com.example.demo;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/games")
public class GameAdminController {

    private final GameRepository gameRepository;

    public GameAdminController(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    @PostMapping
    public ResponseEntity<?> addGame(@RequestBody Game game) {

        if (!validGame(game)) {
            return ResponseEntity.badRequest()
                    .body("Title and genre are required");
        }

        return ResponseEntity.status(201)
                .body(gameRepository.save(game));
    }

    @PutMapping("/{id}")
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

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGame(@PathVariable Long id) {

        if (!gameRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        gameRepository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    private boolean validGame(Game game) {

        return game.getId() == null
                && game.getTitle() != null
                && !game.getTitle().isBlank()
                && game.getGenre() != null
                && !game.getGenre().isBlank();
    }
}