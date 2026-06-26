package com.firstclub.membership.tier;

import com.firstclub.membership.enums.Tier;
import org.springframework.stereotype.Component;

import java.util.EnumMap;

import java.util.Map;

@Component
public class TierQualifierFactory {

    private final Map<Tier, Qualifier> qualifierMap = new EnumMap<>(Tier.class);

    public Qualifier getQualifier(Tier tier) {
        return qualifierMap.computeIfAbsent(tier, t -> switch (t) {
            case GOLD -> new GoldTierQualifier();
            case SILVER -> new SilverTierQualifier();
            case PLATINUM -> new PlatinumTierQualifier();
        });
    }
}
