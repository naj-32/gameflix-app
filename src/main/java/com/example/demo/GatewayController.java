package com.example.demo;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@RestController
public class GatewayController {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @RequestMapping({
            "/api/auth/**",
            "/api/users/**",
            "/api/games/**",
            "/api/subscriptions/**",
            "/api/admin/**"
    })
    public ResponseEntity<?> forward(
            HttpServletRequest request,
            @RequestBody(required = false) String body) {

        String path = request.getRequestURI();
        String service;

        if (matches(path, "/api/auth")
                || matches(path, "/api/users")
                || matches(path, "/api/admin/users")) {

            service = "http://user-service:8080";

        } else if (matches(path, "/api/games")
                || matches(path, "/api/admin/games")) {

            service = "http://catalog-service:8080";

        } else if (matches(path, "/api/subscriptions")
                || matches(path, "/api/admin/subscriptions")) {

            service = "http://subscription-service:8080";

        } else {
            return ResponseEntity.notFound().build();
        }

        try {
            String query = request.getQueryString();

            String url = service + path
                    + (query == null ? "" : "?" + query);

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json");

            String authorization =
                    request.getHeader("Authorization");

            if (authorization != null) {
                builder.header("Authorization", authorization);
            }

            builder.method(
                    request.getMethod(),
                    body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body)
            );

            HttpResponse<String> response = client.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 204) {
                return ResponseEntity.noContent().build();
            }

            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("application/json");

            return ResponseEntity.status(response.statusCode())
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(response.body());

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            return ResponseEntity.status(503)
                    .body(Map.of("error", "Service unavailable"));

        } catch (Exception exception) {

            return ResponseEntity.status(503)
                    .body(Map.of("error", "Service unavailable"));
        }
    }

    private boolean matches(String path, String prefix) {
        return path.equals(prefix)
                || path.startsWith(prefix + "/");
    }
}