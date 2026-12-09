package com.example.demo;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.List;
@org.springframework.context.annotation.Profile("legacy")
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameRepository gameRepository;

    public GameController(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    @GetMapping
    public List<Game> getGames(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String genre) {

        if (search != null && !search.isBlank()
                && genre != null && !genre.isBlank()) {
            return gameRepository
                    .findByTitleContainingIgnoreCaseAndGenreIgnoreCase(
                            search, genre);
        }

        if (search != null && !search.isBlank()) {
            return gameRepository
                    .findByTitleContainingIgnoreCase(search);
        }

        if (genre != null && !genre.isBlank()) {
            return gameRepository.findByGenreIgnoreCase(genre);
        }

        return gameRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Game> getGame(@PathVariable Long id) {
        return gameRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}