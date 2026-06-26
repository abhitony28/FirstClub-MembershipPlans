package com.firstclub.membership.dto;

import com.firstclub.membership.enums.SubscriptionAction;

import java.time.LocalDateTime;

/**
 * API-facing view of a subscription history entry, decoupling the response from the
 * internal {@code SubscriptionHistory} model.
 */
public record SubscriptionHistoryResponse(
        Integer id,
        Integer userId,
        Integer subscriptionPlanId,
        Integer previousPlanId,
        SubscriptionAction action,
        String remarks,
        LocalDateTime actionDate) {
}
