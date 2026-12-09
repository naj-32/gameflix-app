package com.example.demo;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/subscriptions")
public class SubscriptionAdminController {

    private final SubscriptionRepository subscriptionRepository;

    public SubscriptionAdminController(
            SubscriptionRepository subscriptionRepository) {

        this.subscriptionRepository = subscriptionRepository;
    }

    @GetMapping
    public List<Subscription> getSubscriptions() {
        return subscriptionRepository.findAll();
    }

    @PutMapping("/{id}/cancel")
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
}