package com.firstclub.membership.Controller;

import com.firstclub.membership.dto.ModifySubscriptionRequest;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.dto.SubscriptionHistoryResponse;
import com.firstclub.membership.dto.SubscriptionPlanResponse;
import com.firstclub.membership.dto.UserSubscriptionResponse;
import com.firstclub.membership.Service.UserSubscriptionService;
import com.firstclub.membership.common.ApiVersion;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiVersion.V1 + "/users/{userId}/subscription")
public class UserSubscriptionController {

    private final UserSubscriptionService userSubscriptionService;

    public UserSubscriptionController(UserSubscriptionService userSubscriptionService) {
        this.userSubscriptionService = userSubscriptionService;
    }

    @GetMapping
    public UserSubscriptionResponse getCurrentSubscription(@PathVariable Integer userId) {
        return userSubscriptionService.getCurrentSubscription(userId);
    }

    @PostMapping
    public ResponseEntity<UserSubscriptionResponse> subscribe(
            @PathVariable Integer userId,
            @Valid @RequestBody SubscribeRequest request) {
        UserSubscriptionResponse response = userSubscriptionService.subscribe(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/cancel")
    public UserSubscriptionResponse cancelSubscription(@PathVariable Integer userId) {
        return userSubscriptionService.cancelSubscription(userId);
    }

    @GetMapping("/all")
    public List<SubscriptionPlanResponse> getEligibleSubscriptionPlans(@PathVariable Integer userId) {
        return userSubscriptionService.getEligibleSubscriptionPlans(userId);
    }

    @PutMapping
    public UserSubscriptionResponse modifySubscription(
            @PathVariable Integer userId,
            @Valid @RequestBody ModifySubscriptionRequest request) {
        return userSubscriptionService.modifySubscription(userId, request);
    }

    @GetMapping("/history")
    public List<SubscriptionHistoryResponse> getSubscriptionHistory(@PathVariable Integer userId) {
        return userSubscriptionService.getSubscriptionHistory(userId);
    }
}
