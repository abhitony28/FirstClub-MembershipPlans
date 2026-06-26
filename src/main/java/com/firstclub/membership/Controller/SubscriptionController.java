package com.firstclub.membership.Controller;

import com.firstclub.membership.model.SubscriptionPlan;
import com.firstclub.membership.Service.SubscriptionService;
import com.firstclub.membership.common.ApiVersion;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiVersion.V1 + "/subscription")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PostMapping
    public ResponseEntity<SubscriptionPlan> createSubscription(@RequestBody SubscriptionPlan subscriptionPlan) {
        Integer id = subscriptionService.createSubscription(subscriptionPlan);
        return ResponseEntity.status(HttpStatus.CREATED).body(subscriptionService.getSubscriptionById(id).orElseThrow());
    }

    @GetMapping
    public List<SubscriptionPlan> getSubscriptionPlans() {
        return subscriptionService.getAllSubscriptions();
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubscriptionPlan> getSubscriptionPlan(@PathVariable Integer id) {
        return subscriptionService.getSubscriptionById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubscriptionPlan> updateSubscriptionPlan(
            @PathVariable Integer id,
            @RequestBody SubscriptionPlan subscriptionPlan) {
        return subscriptionService.updateSubscription(id, subscriptionPlan)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubscriptionPlan(@PathVariable Integer id) {
        if (subscriptionService.deleteSubscription(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
