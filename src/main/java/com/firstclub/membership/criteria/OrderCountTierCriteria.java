package com.firstclub.membership.criteria;

import com.firstclub.membership.tier.TierEvaluationContext;

public class OrderCountTierCriteria implements TierCriteria {

    int orderCount;

    public OrderCountTierCriteria(int orderCount) {
        this.orderCount = orderCount;
    }

    @Override
    public String getName() {
        return "ORDER_COUNT";
    }

    @Override
    public boolean isSatisfiedForTier(TierEvaluationContext context) {
        return context.getOrderCount() >= orderCount;
    }

}
