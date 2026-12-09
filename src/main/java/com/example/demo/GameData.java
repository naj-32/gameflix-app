package com.example.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;


public class GameData implements CommandLineRunner {

    private final GameRepository gameRepository;

    public GameData(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    @Override
    public void run(String... args) {

        addGame("Red Dead Redemption 2", "Action",
                "Explore the American frontier in an open-world adventure.",
                "PC, PlayStation, Xbox", "Rockstar Games", "1174180");

        addGame("Elden Ring", "RPG",
                "Explore a fantasy world filled with challenging enemies.",
                "PC, PlayStation, Xbox", "FromSoftware", "1245620");

        addGame("Cyberpunk 2077", "RPG",
                "Explore the futuristic streets of Night City.",
                "PC, PlayStation, Xbox", "CD Projekt Red", "1091500");

        addGame("Forza Horizon 5", "Racing",
                "Race across an open-world version of Mexico.",
                "PC, Xbox, PlayStation", "Playground Games", "1551360");

        addGame("Stardew Valley", "Simulation",
                "Build a farm and explore a peaceful rural community.",
                "PC, Console, Mobile", "ConcernedApe", "413150");

        addGame("Grand Theft Auto V", "Action",
                "Explore Los Santos in an open-world action adventure.",
                "PC, PlayStation, Xbox", "Rockstar Games", "271590");

        addGame("Hogwarts Legacy", "RPG",
                "Experience an adventure in the wizarding world.",
                "PC, PlayStation, Xbox, Switch", "Avalanche Software", "990080");

        addGame("Terraria", "Adventure",
                "Explore, build and fight in a sandbox world.",
                "PC, Console, Mobile", "Re-Logic", "105600");

        addGame("Ghost of Tsushima", "Action",
                "Explore feudal Japan as a samurai defending his homeland.",
                "PC, PlayStation", "Sucker Punch Productions", "2215430");

        addGame("Mortal Kombat 1", "Fighting",
                "Compete against powerful fighters in intense combat.",
                "PC, PlayStation, Xbox, Switch", "NetherRealm Studios", "1971870");

        addGame("God of War", "Action",
                "Follow Kratos and Atreus on a journey through Norse mythology.",
                "PC, PlayStation", "Santa Monica Studio", "1593500");
    }

    private void addGame(String title, String genre,
                         String description, String platform,
                         String developer, String steamId) {

        if (gameRepository.existsByTitleIgnoreCase(title)) {
            return;
        }

        Game game = new Game();

        game.setTitle(title);
        game.setGenre(genre);
        game.setDescription(description);
        game.setPlatform(platform);
        game.setDeveloper(developer);

        game.setImageUrl(
                "https://cdn.akamai.steamstatic.com/steam/apps/"
                        + steamId + "/header.jpg");

        gameRepository.save(game);
    }
}