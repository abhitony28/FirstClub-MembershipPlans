package com.firstclub.membership.dto;

import com.firstclub.membership.enums.Plan;
import com.firstclub.membership.enums.Tier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class UserSubscriptionResponse {

    private Integer userSubscriptionId;
    private Integer userId;
    private Integer subscriptionPlanId;
    private Tier tier;
    private Plan plan;
    private BigDecimal amount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

    public UserSubscriptionResponse() {
    }

    public Integer getUserSubscriptionId() {
        return userSubscriptionId;
    }

    public void setUserSubscriptionId(Integer userSubscriptionId) {
        this.userSubscriptionId = userSubscriptionId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getSubscriptionPlanId() {
        return subscriptionPlanId;
    }

    public void setSubscriptionPlanId(Integer subscriptionPlanId) {
        this.subscriptionPlanId = subscriptionPlanId;
    }

    public Tier getTier() {
        return tier;
    }

    public void setTier(Tier tier) {
        this.tier = tier;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }
}
