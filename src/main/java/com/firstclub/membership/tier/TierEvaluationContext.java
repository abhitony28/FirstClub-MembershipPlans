package com.firstclub.membership.tier;

import com.firstclub.membership.model.User;

import java.util.Collections;
import java.util.Set;

public class TierEvaluationContext {

    private final Integer userId;
    private final Integer orderCount;
    private final Integer monthlyOrderValue;
    private final Set<String> cohorts;

    public TierEvaluationContext(User user) {
        this.userId = user.getId();
        this.orderCount = user.getOrderCount() != null ? user.getOrderCount() : 0;
        this.monthlyOrderValue = user.getMonthlyOrderValue() != null ? user.getMonthlyOrderValue() : 0;
        this.cohorts = user.getCohorts() != null ? user.getCohorts() : Collections.emptySet();
    }

    public Integer getUserId() {
        return userId;
    }

    public Integer getOrderCount() {
        return orderCount;
    }

    public Integer getMonthlyOrderValue() {
        return monthlyOrderValue;
    }

    public Set<String> getCohorts() {
        return cohorts;
    }

    @Override
    public String toString() {
        return "TierEvaluationContext{" +
                "userId=" + userId +
                ", orderCount=" + orderCount +
                ", monthlyOrderValue=" + monthlyOrderValue +
                '}';
    }
}
