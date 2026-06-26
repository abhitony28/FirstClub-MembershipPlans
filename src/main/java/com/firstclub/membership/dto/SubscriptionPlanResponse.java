package com.firstclub.membership.dto;

import com.firstclub.membership.enums.Plan;
import com.firstclub.membership.enums.Tier;

import java.math.BigDecimal;

/**
 * API-facing view of a subscription plan. Keeps the internal {@code SubscriptionPlan} model
 * (and fields like {@code isActive}) out of controller responses.
 */
public record SubscriptionPlanResponse(
        Integer subscriptionPlanId,
        Tier tier,
        Plan plan,
        BigDecimal amount) {
}
