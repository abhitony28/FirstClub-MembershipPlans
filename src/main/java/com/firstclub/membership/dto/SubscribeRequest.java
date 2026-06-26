package com.firstclub.membership.dto;

import jakarta.validation.constraints.NotNull;

public class SubscribeRequest {

    @NotNull(message = "subscriptionPlanId is required")
    private Integer subscriptionPlanId;

    public SubscribeRequest() {
    }

    public Integer getSubscriptionPlanId() {
        return subscriptionPlanId;
    }

    public void setSubscriptionPlanId(Integer subscriptionPlanId) {
        this.subscriptionPlanId = subscriptionPlanId;
    }
}
