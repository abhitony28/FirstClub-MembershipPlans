package com.firstclub.membership.dto;

import jakarta.validation.constraints.NotNull;

public class ModifySubscriptionRequest {

    @NotNull(message = "newSubscriptionPlanId is required")
    private Integer newSubscriptionPlanId;

    public ModifySubscriptionRequest() {
    }

    public Integer getNewSubscriptionPlanId() {
        return newSubscriptionPlanId;
    }

    public void setNewSubscriptionPlanId(Integer newSubscriptionPlanId) {
        this.newSubscriptionPlanId = newSubscriptionPlanId;
    }
}
