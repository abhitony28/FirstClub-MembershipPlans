package com.firstclub.membership.tier;

import com.firstclub.membership.criteria.MonthlyOrderValueTierCriteria;
import com.firstclub.membership.criteria.OrderCountTierCriteria;

import java.util.List;

public class GoldTierQualifier extends Qualifier {

    public GoldTierQualifier() {
        super(List.of(
                new MonthlyOrderValueTierCriteria(100),
                new OrderCountTierCriteria(200)
                )
        );
    }
}
