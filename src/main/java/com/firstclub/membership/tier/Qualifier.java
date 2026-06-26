package com.firstclub.membership.tier;

import com.firstclub.membership.criteria.TierCriteria;

import java.util.List;

public abstract class Qualifier {

    List<TierCriteria> criteriaList;

    public Qualifier(List<TierCriteria> criteriaList) {
        this.criteriaList = criteriaList;
    }

    public boolean isQualified(TierEvaluationContext context) {

        List<String> failedCriteria = criteriaList.stream()
                .filter(c -> !c.isSatisfiedForTier(context))
                .map(TierCriteria::getName)
                .toList();

        return failedCriteria.isEmpty();
    }
}
