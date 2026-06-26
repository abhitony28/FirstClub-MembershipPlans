package com.firstclub.membership.criteria;

import com.firstclub.membership.tier.TierEvaluationContext;

public class MonthlyOrderValueTierCriteria implements TierCriteria {

    int monthlyOrderValue;

    public MonthlyOrderValueTierCriteria(int monthlyOrderValue) {
        this.monthlyOrderValue = monthlyOrderValue;
    }

    @Override
    public String getName() {
        return "MONTHLY_ORDER_VALUE";
    }

    @Override
    public boolean isSatisfiedForTier(TierEvaluationContext context) {
        return context.getMonthlyOrderValue() >= monthlyOrderValue;
    }
}
