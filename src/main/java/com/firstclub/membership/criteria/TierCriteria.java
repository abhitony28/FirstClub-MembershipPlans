package com.firstclub.membership.criteria;

import com.firstclub.membership.tier.TierEvaluationContext;

public interface TierCriteria {

    String getName();

    boolean isSatisfiedForTier(TierEvaluationContext context) ;
}
