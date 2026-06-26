package com.firstclub.membership.tier;

import com.firstclub.membership.criteria.MonthlyOrderValueTierCriteria;
import com.firstclub.membership.criteria.OrderCountTierCriteria;

import java.util.List;

public class PlatinumTierQualifier extends Qualifier {

    public PlatinumTierQualifier() {
        super(List.of(
                new MonthlyOrderValueTierCriteria(100),
                new OrderCountTierCriteria(200)
                )
        );
    }
}
