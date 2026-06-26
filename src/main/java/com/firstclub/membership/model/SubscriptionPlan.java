package com.firstclub.membership.model;

import com.firstclub.membership.enums.Plan;
import com.firstclub.membership.enums.Tier;

import java.math.BigDecimal;

public class SubscriptionPlan {

    Integer id;
    Tier tier;
    Plan plan;
    BigDecimal amount;
    Boolean isActive;

    public SubscriptionPlan() {
    }

    public SubscriptionPlan(Tier tier, Plan plan, BigDecimal amount, Boolean isActive) {
        this.tier = tier;
        this.plan = plan;
        this.amount = amount;
        this.isActive = isActive;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
