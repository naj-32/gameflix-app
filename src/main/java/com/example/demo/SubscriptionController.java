package com.example.demo;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
@org.springframework.context.annotation.Profile("legacy")
@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;

    public SubscriptionController(
            SubscriptionRepository subscriptionRepository,
            UserRepository userRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.userRepository = userRepository;
    }

    private Long getUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow()
                .getId();
    }

    @GetMapping
    public ResponseEntity<?> getSubscription(
            Authentication authentication) {

        return subscriptionRepository
                .findByUserId(getUserId(authentication))
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(
                        Map.of("status", "NONE")));
    }

    @PostMapping
    public ResponseEntity<?> selectPlan(
            Authentication authentication,
            @RequestBody Map<String, String> request) {

        return savePlan(authentication, request);
    }

    @PutMapping
    public ResponseEntity<?> updatePlan(
            Authentication authentication,
            @RequestBody Map<String, String> request) {

        return savePlan(authentication, request);
    }

    private ResponseEntity<?> savePlan(
            Authentication authentication,
            Map<String, String> request) {

        String plan = request.get("plan");

        if (plan == null ||
                !List.of("Basic", "Standard", "Premium")
                        .contains(plan)) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", "Invalid subscription plan"));
        }

        Long userId = getUserId(authentication);

        Subscription subscription = subscriptionRepository
                .findByUserId(userId)
                .orElseGet(Subscription::new);

        if (subscription.getStartDate() == null ||
                !"ACTIVE".equals(subscription.getStatus())) {
            subscription.setStartDate(LocalDate.now());
        }

        subscription.setUserId(userId);
        subscription.setPlan(plan);
        subscription.setStatus("ACTIVE");

        return ResponseEntity.ok(
                subscriptionRepository.save(subscription));
    }

    @DeleteMapping
    public ResponseEntity<?> cancelSubscription(
            Authentication authentication) {

        return subscriptionRepository
                .findByUserId(getUserId(authentication))
                .<ResponseEntity<?>>map(subscription -> {

                    subscription.setStatus("CANCELLED");

                    return ResponseEntity.ok(
                            subscriptionRepository.save(subscription));

                })
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }
}