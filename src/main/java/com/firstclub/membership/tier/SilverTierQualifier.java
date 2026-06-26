package com.firstclub.membership.tier;

import com.firstclub.membership.criteria.MonthlyOrderValueTierCriteria;
import com.firstclub.membership.criteria.OrderCountTierCriteria;

import java.util.List;

public class SilverTierQualifier extends Qualifier {

    public SilverTierQualifier() {
        super(List.of(
                new OrderCountTierCriteria(200),
                new MonthlyOrderValueTierCriteria(300)
                )
        );
    }
}
